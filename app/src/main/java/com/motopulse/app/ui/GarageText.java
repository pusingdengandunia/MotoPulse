package com.motopulse.app.ui;

import androidx.annotation.StringRes;

import com.motopulse.app.R;
import com.motopulse.app.domain.Component;
import com.motopulse.app.domain.MotorcycleType;
import com.motopulse.app.util.Constants;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class GarageText {
    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM uuuu", INDONESIAN);

    private GarageText() {
    }

    @StringRes static int typeLabel(MotorcycleType type) {
        return switch (type) {
            case AUTOMATIC -> R.string.type_automatic;
            case UNDERBONE -> R.string.type_underbone;
            case SPORT -> R.string.type_sport;
        };
    }

    @StringRes static int componentLabel(Component component) {
        return switch (component) {
            case ENGINE_OIL -> R.string.component_oil;
            case BRAKE_PADS -> R.string.component_brakes;
            case DRIVE -> R.string.component_drive;
            case TIRES -> R.string.component_tires;
        };
    }

    static String kilometers(double value, boolean groupDigits) {
        NumberFormat number = NumberFormat.getNumberInstance(INDONESIAN);
        number.setMaximumFractionDigits(Constants.ODOMETER_DECIMAL_PLACES);
        number.setGroupingUsed(groupDigits);
        return number.format(value);
    }

    static String date(LocalDate value) {
        return DATE.format(value);
    }
}
