package za.co.dbamonitor.dto;
import jakarta.validation.constraints.*;
public record SqlConnectionRequest(
 @NotBlank String server, @NotNull @Min(1) @Max(65535) Integer port,
 @NotBlank String database, @NotBlank String username, @NotBlank String password) {}
