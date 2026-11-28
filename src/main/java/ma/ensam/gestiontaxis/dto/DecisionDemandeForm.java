package ma.ensam.gestiontaxis.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO de formulaire pour la décision (acceptation ou refus) d'une demande (F13).
 */
public class DecisionDemandeForm {

    @NotNull(message = "La demande est obligatoire.")
    @Positive(message = "L'identifiant de la demande doit être strictement positif.")
    private Long demandeId;

    @NotNull(message = "La décision (accepter ou refuser) est obligatoire.")
    private Boolean accepter;

    @Size(max = 255, message = "Le motif de décision ne doit pas dépasser 255 caractères.")
    private String motifDecision;

    public DecisionDemandeForm() {
    }

    public Long getDemandeId() {
        return demandeId;
    }

    public void setDemandeId(Long demandeId) {
        this.demandeId = demandeId;
    }

    public Boolean getAccepter() {
        return accepter;
    }

    public void setAccepter(Boolean accepter) {
        this.accepter = accepter;
    }

    public String getMotifDecision() {
        return motifDecision;
    }

    public void setMotifDecision(String motifDecision) {
        this.motifDecision = motifDecision;
    }
}
