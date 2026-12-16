package my.edu.taylors.ap.scenario.mine;

import dev.langchain4j.model.output.structured.Description;

public record AppointmentRequest(
        @Description("Pet name or ID exactly as the owner wrote it, e.g. Mochi or PET-001. null if not mentioned.")
        String petNameOrId,
        @Description("Service code from the service list. null if the owner did not say or it is unclear.")
        String serviceCode,
        @Description("Date as yyyy-MM-dd, worked out from today's date. null if no date was given.")
        String date,
        @Description("Day of the week the owner named, in English Capitals, e.g. THURSDAY. null if none.")
        String weekday,
        @Description("TODAY or TOMORROW if the owner said so, otherwise null.")
        String relativeDay,
        @Description("Start time in 24-hour HH:mm. null if no time was given.")
        String startTime
) {
}
