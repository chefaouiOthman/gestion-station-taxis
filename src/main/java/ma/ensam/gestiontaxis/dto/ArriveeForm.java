package ma.ensam.gestiontaxis.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO de formulaire pour l'enregistrement de l'arrivée d'un taxi dans une file (F9).
 */
public class ArriveeForm {

    @NotNull(message = "Le taxi est obligatoire.")
    @Positive(message = "L'identifiant du taxi doit être strictement positif.")
    private Long taxiId;

    @NotNull(message = "La file d'attente est obligatoire.")
    @Positive(message = "L'identifiant de la file d'attente doit être strictement positif.")
    private Long fileAttenteId;

    public ArriveeForm() {
    }

    public Long getTaxiId() {
        return taxiId;
    }

    public void setTaxiId(Long taxiId) {
        this.taxiId = taxiId;
    }

    public Long getFileAttenteId() {
        return fileAttenteId;
    }

    public void setFileAttenteId(Long fileAttenteId) {
        this.fileAttenteId = fileAttenteId;
    }
}
