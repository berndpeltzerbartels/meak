package dev.meak.theme.example;

import lombok.RequiredArgsConstructor;
import dev.meak.ModelData;
import dev.meak.Frontlet;
import dev.meak.theme.example.contact.ContactService;
import dev.meak.theme.example.contact.ContactType;

@Frontlet
@RequiredArgsConstructor
public class DashboardFrontlet {

    private final ContactService contactService;

    @ModelData
    public DashboardStats stats() {
        return new DashboardStats(
                contactService.count(),
                contactService.countByType(ContactType.CUSTOMER),
                contactService.countByType(ContactType.LEAD)
        );
    }

    public record DashboardStats(
            long totalContacts,
            long customers,
            long leads
    ) {
    }
}
