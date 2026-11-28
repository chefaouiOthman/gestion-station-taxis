package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "depart")
@Getter
@Setter
@NoArgsConstructor
public class Depart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entree_file_id", nullable = false, unique = true)
    private EntreeFile entreeFile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chauffeur_id", nullable = false)
    private Chauffeur chauffeur;

    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    @Column(name = "places_occupees", nullable = false)
    private int placesOccupees;

    @Column(nullable = false)
    private boolean complet;

    @Column(name = "hors_ordre", nullable = false)
    private boolean horsOrdre;
}