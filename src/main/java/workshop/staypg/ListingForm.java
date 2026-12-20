package workshop.staypg;

import org.springframework.validation.Errors;

public record ListingForm(String name, String locality, String roomNumber, Integer capacity,
                          Integer rent, Integer deposit) {
    void validate(boolean newProperty, Errors errors) {
        if (newProperty) {
            text(errors, "name", name, 255);
            text(errors, "locality", locality, 255);
            number(errors, "rent", rent, 1);
            number(errors, "deposit", deposit, 0);
        }
        text(errors, "roomNumber", roomNumber, 240);
        number(errors, "capacity", capacity, 1);
        if (capacity != null && capacity > 1000)
            errors.rejectValue("capacity", "range", "Enter at most 1000 beds per room.");
    }

    private static void text(Errors errors, String field, String value, int limit) {
        if (value == null || value.isBlank())
            errors.rejectValue(field, "required", "This field is required.");
        else if (value.strip().length() > limit)
            errors.rejectValue(field, "length", "Enter at most " + limit + " characters.");
    }

    private static void number(Errors errors, String field, Integer value, int minimum) {
        if (!errors.hasFieldErrors(field) && (value == null || value < minimum))
            errors.rejectValue(field, "range", "Enter a whole number of at least " + minimum + ".");
    }
}
