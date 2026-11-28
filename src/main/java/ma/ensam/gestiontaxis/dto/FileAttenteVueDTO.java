package ma.ensam.gestiontaxis.dto;

import ma.ensam.gestiontaxis.entity.EntreeFile;
import ma.ensam.gestiontaxis.entity.FileAttente;

import java.util.List;

/**
 * DTO de consultation représentant une file d'attente active et ses entrées en attente dans l'ordre FIFO.
 *
 * @param fileAttente      file d'attente concernée
 * @param entreesEnAttente liste ordonnée des entrées EN_ATTENTE (vide si aucun taxi en file)
 */
public record FileAttenteVueDTO(
        FileAttente fileAttente,
        List<EntreeFile> entreesEnAttente
) {
}
