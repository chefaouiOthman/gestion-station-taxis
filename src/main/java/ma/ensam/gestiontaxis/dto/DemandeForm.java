package ma.ensam.gestiontaxis.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ma.ensam.gestiontaxis.enums.TypeDemande;

/**
 * DTO de formulaire pour la création d'une demande parmi les cinq types autorisés (F12).
 */
public class DemandeForm {

    @NotNull(message = "L'entrée de file est obligatoire.")
    @Positive(message = "L'identifiant de l'entrée de file doit être strictement positif.")
    private Long entreeFileId;

    @NotNull(message = "Le type de demande est obligatoire.")
    private TypeDemande type;

    @Positive(message = "L'identifiant du taxi remplaçant doit être strictement positif.")
    private Long taxiRemplacantId;

    @Positive(message = "L'identifiant de la file cible doit être strictement positif.")
    private Long fileCibleId;

    public DemandeForm() {
    }

    /**
     * Vérifie la cohérence entre le type de demande et la présence de {@code taxiRemplacantId} ou {@code fileCibleId}.
     *
     * @return {@code true} si {@code type} est absent (géré par {@code @NotNull}) ou si la combinaison est valide
     */
    @AssertTrue(message = "Les champs complémentaires doivent correspondre au type de demande sélectionné.")
    public boolean isConfigurationValide() {
        if (type == null) {
            return true;
        }
        return switch (type) {
            case REMPLACEMENT_VEHICULE -> taxiRemplacantId != null && fileCibleId == null;
            case CHANGEMENT_DESTINATION -> taxiRemplacantId == null && fileCibleId != null;
            case EXCEPTION_FIFO, PANNE, PAUSE -> taxiRemplacantId == null && fileCibleId == null;
        };
    }

    public Long getEntreeFileId() {
        return entreeFileId;
    }

    public void setEntreeFileId(Long entreeFileId) {
        this.entreeFileId = entreeFileId;
    }

    public TypeDemande getType() {
        return type;
    }

    public void setType(TypeDemande type) {
        this.type = type;
    }

    public Long getTaxiRemplacantId() {
        return taxiRemplacantId;
    }

    public void setTaxiRemplacantId(Long taxiRemplacantId) {
        this.taxiRemplacantId = taxiRemplacantId;
    }

    public Long getFileCibleId() {
        return fileCibleId;
    }

    public void setFileCibleId(Long fileCibleId) {
        this.fileCibleId = fileCibleId;
    }
}
