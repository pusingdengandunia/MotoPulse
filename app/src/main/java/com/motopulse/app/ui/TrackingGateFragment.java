package com.motopulse.app.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.os.Build;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Surface;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.GoogleMapOptions;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapStyleOptions;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.motopulse.app.R;
import com.motopulse.app.data.Motorcycle;
import com.motopulse.app.domain.TripStatus;
import com.motopulse.app.service.TripRecordingService;
import com.motopulse.app.service.TripRuntime;
import com.motopulse.app.data.TrackingLocationSource;
import com.motopulse.app.databinding.FragmentTrackingBinding;
import com.motopulse.app.util.Constants;
import com.motopulse.app.util.TrackingCompass;

public final class TrackingGateFragment extends Fragment {
    private static final String PERMISSION_PREFS = "tracking_permissions";
    private static final String LOCATION_REQUESTED_KEY = "location_requested";
    private static final String MAPS_METADATA_KEY = "com.google.android.geo.API_KEY";

    private FragmentTrackingBinding binding;
    private TrackingViewModel model;
    private TrackingLocationSource locationSource;
    private TrackingCompass compass;
    private GoogleMap map;
    private Marker marker;
    private boolean profileReady;
    private boolean requestingLocation;
    private boolean mapRequested;
    private boolean hasCenteredCamera;
    private boolean sourcesStarted;
    private boolean readyRendered;
    private boolean startAfterNotificationResult;
    private final TripMapRoute recordedRoute = new TripMapRoute();
    private TripRuntime.State recording;

    private final Runnable expirePosition = this::scheduleFixExpiry;
    private final ActivityResultLauncher<String[]> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                requestingLocation = false;
                refreshTracking();
            });

    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                startAfterNotificationResult = true;
                maybeStartRecording();
            });

    public TrackingGateFragment() {
        super(R.layout.fragment_tracking);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentTrackingBinding.bind(view);
        model = new ViewModelProvider(this).get(TrackingViewModel.class);
        locationSource = new TrackingLocationSource(requireContext());
        compass = new TrackingCompass(requireContext(), () -> view.getDisplay() == null
                ? Surface.ROTATION_0 : view.getDisplay().getRotation(), model::onCompassHeading);
        renderReadiness(false);
        binding.myLocation.setOnClickListener(button -> recenter());
        binding.startRide.setOnClickListener(button -> onRideAction());
        binding.pauseRide.setOnClickListener(button -> {
            if (recording != null) {
                String command = recording.trip().status == TripStatus.PAUSED
                        ? TripRecordingService.RESUME : TripRecordingService.PAUSE;
                TripRuntime.command(requireContext(), command, recording.trip().id);
            }
        });
        TripRuntime.state().observe(getViewLifecycleOwner(), this::renderRecording);
        TripRuntime.starting().observe(getViewLifecycleOwner(), starting -> updateStartButton());
        binding.trackingNotice.openSettings.setOnClickListener(button -> openAppSettings());

        model.position().observe(getViewLifecycleOwner(), this::renderPosition);
        model.following().observe(getViewLifecycleOwner(), follow -> renderLocationButton());
        binding.telemetry.addOnLayoutChangeListener((child, l, t, r, b, oldL, oldT, oldR, oldB) ->
                updateMapPadding());
        binding.mapControls.addOnLayoutChangeListener((child, l, t, r, b, oldL, oldT, oldR, oldB) ->
                updateMapPadding());

        GarageViewModel garage = new ViewModelProvider(requireActivity()).get(GarageViewModel.class);
        garage.motorcycle().observe(getViewLifecycleOwner(), this::onMotorcycle);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshTracking();
        maybeStartRecording();
    }

    @Override
    public void onPause() {
        stopSources();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        stopSources();
        recordedRoute.clear();
        recording = null;
        if (marker != null) {
            marker.remove();
        }
        if (map != null) {
            map.setOnCameraMoveStartedListener(null);
            map.setOnMarkerClickListener(null);
        }
        map = null;
        marker = null;
        mapRequested = false;
        hasCenteredCamera = false;
        profileReady = false;
        readyRendered = false;
        binding = null;
        super.onDestroyView();
    }

    private void onMotorcycle(Motorcycle motorcycle) {
        profileReady = motorcycle != null;
        if (motorcycle == null) {
            NavController nav = NavHostFragment.findNavController(this);
            NavDestination destination = nav.getCurrentDestination();
            if (destination != null && destination.getId() == R.id.trackingFragment) {
                nav.navigate(R.id.motorcycleProfileFragment);
            }
            return;
        }
        binding.motorcycleName.setText(motorcycle.name);
        binding.odometer.setText(getString(R.string.tracking_odometer,
                GarageText.kilometers(motorcycle.currentOdometerKm, true)));
        refreshTracking();
        maybeStartRecording();
    }

    private void refreshTracking() {
        if (binding == null || !isResumed() || !profileReady) {
            return;
        }
        Context context = requireContext();
        if (!hasPrecisePermission()) {
            model.clearFix();
            if (requestingLocation) {
                return;
            }
            if (!context.getSharedPreferences(PERMISSION_PREFS, Context.MODE_PRIVATE)
                    .getBoolean(LOCATION_REQUESTED_KEY, false)
                    && !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
                requestLocation();
            } else {
                showNotice(R.string.tracking_permission_title, R.string.tracking_permission_detail, true);
            }
            return;
        }
        if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
                != ConnectionResult.SUCCESS) {
            showNotice(R.string.tracking_map_unavailable, R.string.tracking_play_services, false);
            return;
        }
        if (!hasMapsKey(context)) {
            showNotice(R.string.tracking_map_unavailable, R.string.tracking_map_setup, false);
            return;
        }

        binding.trackingNotice.getRoot().setVisibility(View.GONE);
        binding.trackingContent.setVisibility(View.VISIBLE);
        requestMap();
        scheduleFixExpiry();
        if (!sourcesStarted) {
            sourcesStarted = true;
            compass.start();
            locationSource.start(location -> {
                model.onLocation(location);
                scheduleFixExpiry();
            }, this::onLocationUnavailable);
        }
    }

    private void requestLocation() {
        Context context = requireContext();
        context.getSharedPreferences(PERMISSION_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(LOCATION_REQUESTED_KEY, true).apply();
        requestingLocation = true;
        locationPermission.launch(new String[] {
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private boolean hasPrecisePermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean hasMapsKey(Context context) {
        try {
            Bundle metadata = context.getPackageManager().getApplicationInfo(context.getPackageName(),
                    PackageManager.GET_META_DATA).metaData;
            String key = metadata == null ? null : metadata.getString(MAPS_METADATA_KEY);
            return key != null && !key.trim().isEmpty();
        } catch (PackageManager.NameNotFoundException exception) {
            return false;
        }
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void showNotice(@StringRes int title, @StringRes int detail, boolean showSettings) {
        stopSources();
        binding.trackingContent.setVisibility(View.GONE);
        binding.trackingNotice.getRoot().setVisibility(View.VISIBLE);
        binding.trackingNotice.noticeTitle.setText(title);
        binding.trackingNotice.noticeDetail.setText(detail);
        binding.trackingNotice.openSettings.setVisibility(showSettings ? View.VISIBLE : View.GONE);
    }

    private void requestMap() {
        if (mapRequested || getChildFragmentManager().isStateSaved()) {
            return;
        }
        mapRequested = true;
        SupportMapFragment supportMap = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.tracking_map);
        if (supportMap == null) {
            supportMap = SupportMapFragment.newInstance(new GoogleMapOptions().useViewLifecycleInFragment(true));
            getChildFragmentManager().beginTransaction()
                    .add(R.id.tracking_map, supportMap)
                    .commitNow();
        }
        FragmentTrackingBinding targetView = binding;
        supportMap.getMapAsync(googleMap -> {
            if (binding != targetView) {
                return;
            }
            map = googleMap;
            boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
            map.setMapStyle(night ? MapStyleOptions.loadRawResourceStyle(requireContext(),
                    R.raw.tracking_map_dark) : null);
            map.getUiSettings().setCompassEnabled(false);
            map.getUiSettings().setMapToolbarEnabled(false);
            map.setOnMarkerClickListener(clicked -> true);
            map.setOnCameraMoveStartedListener(reason -> {
                if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                    model.setFollowing(false);
                }
            });
            updateMapPadding();
            scheduleFixExpiry();
            renderPosition(model.position().getValue());
            showRecordedRoute();
        });
    }

    private void updateMapPadding() {
        if (map != null && binding != null) {
            int margin = getResources().getDimensionPixelSize(R.dimen.space_md);
            int height = binding.trackingMap.getHeight();
            if (height == 0) {
                return;
            }
            int maxInset = Math.max(0, height - margin);
            int bottom = Math.min(binding.mapControls.getHeight(), maxInset);
            int top = Math.min(binding.telemetry.getHeight() + margin * 2, maxInset - bottom);
            map.setPadding(0, top, 0, bottom);
        }
    }

    private void renderPosition(TrackingViewModel.Position position) {
        if (readyRendered != (position != null)) {
            renderReadiness(position != null);
        }
        if (map == null) {
            return;
        }
        if (position == null) {
            if (marker != null) {
                marker.setVisible(false);
            }
            return;
        }

        LatLng coordinates = new LatLng(position.latitude(), position.longitude());
        if (marker == null) {
            marker = map.addMarker(new MarkerOptions().position(coordinates).anchor(0.5f, 0.5f)
                    .flat(true).title(getString(R.string.tracking_marker_title))
                    .icon(BitmapDescriptorFactory.fromBitmap(markerBitmap())));
        }
        if (marker != null) {
            marker.setPosition(coordinates);
            marker.setVisible(true);
            if (position.headingDegrees() != null) {
                marker.setRotation(position.headingDegrees());
            }
        }
        if (model.isFollowing()) {
            followPosition(coordinates, position.headingDegrees());
        }
    }

    private Bitmap markerBitmap() {
        Drawable arrow = ContextCompat.getDrawable(requireContext(), R.drawable.ic_tracking_marker);
        int size = getResources().getDimensionPixelSize(R.dimen.tracking_marker_size);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        if (arrow != null) {
            arrow.setBounds(0, 0, size, size);
            arrow.draw(new Canvas(bitmap));
        }
        return bitmap;
    }

    private void followPosition(LatLng position, Float bearing) {
        CameraPosition current = map.getCameraPosition();
        CameraPosition.Builder camera = CameraPosition.builder(current).target(position);
        if (!hasCenteredCamera) {
            camera.zoom(Constants.TRACKING_MAP_ZOOM);
            hasCenteredCamera = true;
        }
        if (bearing != null) {
            camera.bearing(bearing);
        }
        CameraPosition next = camera.build();
        if (!next.equals(current)) {
            map.moveCamera(CameraUpdateFactory.newCameraPosition(next));
        }
    }

    private void recenter() {
        if (!hasPrecisePermission()) {
            refreshTracking();
            return;
        }
        model.setFollowing(true);
        renderPosition(model.position().getValue());
    }

    private void renderReadiness(boolean hasFix) {
        readyRendered = hasFix;
        binding.gpsChip.statusLabel.setText(recording == null
                ? hasFix ? R.string.tracking_gps_ready : R.string.tracking_searching
                : recording.trip().status == TripStatus.PAUSED ? R.string.trip_paused : R.string.trip_recording);
        binding.gpsChip.statusLabel.setTextColor(ContextCompat.getColor(requireContext(),
                hasFix ? R.color.colorAccentText : R.color.colorOnSurfaceVariant));
        binding.gpsChip.statusDot.setVisibility(hasFix || recording != null ? View.GONE : View.VISIBLE);
        updateStartButton();
        renderLocationButton();
    }

    private void onRideAction() {
        if (recording != null) {
            TripRuntime.command(requireContext(), TripRecordingService.FINISH, recording.trip().id);
            return;
        }
        MainActivity host = (MainActivity) requireActivity();
        if (host.offerTripRecovery(true)) {
            return;
        }
        if (!hasPrecisePermission()) {
            refreshTracking();
            return;
        }
        var preferences = requireContext().getSharedPreferences(PERMISSION_PREFS, Context.MODE_PRIVATE);
        String requested = "notification_requested";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                && !preferences.getBoolean(requested, false)) {
            preferences.edit().putBoolean(requested, true).apply();
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            startAfterNotificationResult = true;
            maybeStartRecording();
        }
    }

    private void maybeStartRecording() {
        if (startAfterNotificationResult && isResumed() && binding != null && profileReady) {
            startAfterNotificationResult = false;
            if (hasPrecisePermission()) {
                TripRuntime.begin(requireContext(), 0);
            }
        }
    }

    private void renderRecording(TripRuntime.State state) {
        boolean changed = (recording == null) != (state == null)
                || (recording != null && state != null && recording.trip().status != state.trip().status);
        recording = state;
        boolean active = state != null;
        if (changed) {
            binding.startRide.setSelected(active);
            binding.startRide.setText(active ? R.string.trip_finish : R.string.tracking_start);
            binding.startRide.setIconResource(active ? R.drawable.ic_trip_stop : R.drawable.ic_play_arrow);
            binding.pauseRide.setVisibility(active ? View.VISIBLE : View.GONE);
            binding.maxMetric.setVisibility(active ? View.VISIBLE : View.GONE);
            int valueColor = ContextCompat.getColor(requireContext(),
                    active ? R.color.colorOnSurface : R.color.colorOnSurfaceVariant);
            binding.liveSpeed.setTextColor(valueColor);
            binding.liveDistance.setTextColor(valueColor);
            binding.liveDuration.setTextColor(valueColor);
            binding.liveAverage.setTextColor(valueColor);
            renderReadiness(readyRendered);
        }
        if (active) {
            var trip = state.trip();
            binding.liveSpeed.setText(GarageText.kilometers(Math.round(state.speedKmh()), false));
            binding.liveDistance.setText(TripText.distance(requireContext(), trip.distanceKm));
            binding.liveDuration.setText(TripText.duration(trip.durationSec));
            binding.liveAverage.setText(TripText.speed(requireContext(), trip.avgSpeedKmh));
            binding.liveMax.setText(TripText.speed(requireContext(), trip.maxSpeedKmh));
            binding.pauseRide.setText(trip.status == TripStatus.PAUSED ? R.string.trip_resume : R.string.trip_pause);
        } else {
            binding.liveSpeed.setText(R.string.tracking_speed_zero);
            binding.liveDistance.setText(R.string.tracking_distance_zero);
            binding.liveDuration.setText(R.string.tracking_duration_zero);
            binding.liveAverage.setText(R.string.tracking_speed_metric_zero);
        }
        updateStartButton();
        showRecordedRoute();
    }

    private void showRecordedRoute() {
        if (map != null) {
            recordedRoute.show(requireContext(), map,
                    recording == null ? java.util.Collections.emptyList() : recording.route());
        }
    }

    private void updateStartButton() {
        binding.startRide.setEnabled(recording != null
                || (readyRendered && !Boolean.TRUE.equals(TripRuntime.starting().getValue())));
    }

    private void renderLocationButton() {
        boolean follow = model.isFollowing();
        binding.myLocation.setEnabled(readyRendered);
        binding.myLocation.setSelected(follow);
        binding.myLocation.setContentDescription(getString(!readyRendered ? R.string.tracking_location_searching
                : follow ? R.string.tracking_location_follow : R.string.tracking_location_free));
    }

    private void scheduleFixExpiry() {
        if (binding == null) {
            return;
        }
        View view = binding.getRoot();
        view.removeCallbacks(expirePosition);
        long remaining = model.millisUntilFixExpires();
        if (remaining == 0) {
            model.clearFix();
        } else if (isResumed()) {
            view.postDelayed(expirePosition, remaining);
        }
    }

    private void onLocationUnavailable() {
        model.clearFix();
        if (binding != null && isResumed() && !hasPrecisePermission()) {
            showNotice(R.string.tracking_permission_title, R.string.tracking_permission_detail, true);
        }
    }

    private void stopSources() {
        if (binding != null) {
            binding.getRoot().removeCallbacks(expirePosition);
        }
        if (sourcesStarted) {
            compass.stop();
            locationSource.stop();
            sourcesStarted = false;
        }
    }
}
