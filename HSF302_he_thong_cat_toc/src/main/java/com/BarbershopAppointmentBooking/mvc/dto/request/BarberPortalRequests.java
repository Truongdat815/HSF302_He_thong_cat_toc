package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public final class BarberPortalRequests {
    private BarberPortalRequests() {}
    public record Profile(@Size(max=3000) String bio, @Size(max=2048) String instagramUrl) {}
    public record ImageUpload(@NotNull MultipartFile image) {}
    public record PortfolioMetadata(@NotBlank @Size(max=150) String title, @Size(max=2000) String caption) {}
    public record PortfolioUpload(@NotNull @Valid PortfolioMetadata metadata, @NotNull MultipartFile image) {}
    public record PortfolioOrder(@NotNull List<@NotNull Long> ids) {}
    public record Completion(@Size(max=4000) String note) {}
}
