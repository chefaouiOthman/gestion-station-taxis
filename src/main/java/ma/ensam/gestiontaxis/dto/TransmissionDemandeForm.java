package ma.ensam.gestiontaxis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO de formulaire pour la transmission d'une demande au responsable de station (F14).
 */
public class TransmissionDemandeForm {

    @NotNull(message = "La demande est obligatoire.")
    @Positive(message = "L'identifiant de la demande doit être strictement positif.")
    private Long demandeId;

    @NotBlank(message = "Le motif de transmission est obligatoire.")
    @Size(max = 255, message = "Le motif de transmission ne doit pas dépasser 255 caractères.")
    private String motifTransmission;

    public TransmissionDemandeForm() {
    }

    public Long getDemandeId() {
        return demandeId;
    }

    public void setDemandeId(Long demandeId) {
        this.demandeId = demandeId;
    }

    public String getMotifTransmission() {
        return motifTransmission;
    }

    public void setMotifTransmission(String motifTransmission) {
        this.motifTransmission = motifTransmission;
    }
}
