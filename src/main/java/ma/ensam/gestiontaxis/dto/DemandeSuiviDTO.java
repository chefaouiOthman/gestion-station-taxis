package ma.ensam.gestiontaxis.dto;

import ma.ensam.gestiontaxis.entity.Demande;

import java.time.Duration;

/**
 * DTO de consultation pour le suivi d'une demande avec sa durée d'attente calculée dynamiquement.
 *
 * @param demande      demande concernée
 * @param dureeAttente durée d'attente calculée côté service, ou {@code null} pour une demande annulée
 */
public record DemandeSuiviDTO(
        Demande demande,
        Duration dureeAttente
) {
}
