package ma.ensam.gestiontaxis.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * DTO de formulaire pour l'enregistrement du départ d'un taxi en file (F11).
 */
public class DepartForm {

    @NotNull(message = "L'entrée de file est obligatoire.")
    @Positive(message = "L'identifiant de l'entrée de file doit être strictement positif.")
    private Long entreeFileId;

    @NotNull(message = "Le nombre de places occupées est obligatoire.")
    @Min(value = 0, message = "Le nombre de places occupées ne peut pas être négatif.")
    private Integer placesOccupees;

    @NotNull(message = "Veuillez indiquer si le départ non plein est autorisé.")
    private Boolean autoriserDepartNonPlein;

    public DepartForm() {
    }

    public Long getEntreeFileId() {
        return entreeFileId;
    }

    public void setEntreeFileId(Long entreeFileId) {
        this.entreeFileId = entreeFileId;
    }

    public Integer getPlacesOccupees() {
        return placesOccupees;
    }

    public void setPlacesOccupees(Integer placesOccupees) {
        this.placesOccupees = placesOccupees;
    }

    public Boolean getAutoriserDepartNonPlein() {
        return autoriserDepartNonPlein;
    }

    public void setAutoriserDepartNonPlein(Boolean autoriserDepartNonPlein) {
        this.autoriserDepartNonPlein = autoriserDepartNonPlein;
    }
}
