package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.ensam.gestiontaxis.enums.StatutDemande;
import ma.ensam.gestiontaxis.enums.TypeDemande;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "demande")
@Getter
@Setter
@NoArgsConstructor
public class Demande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private TypeDemande type;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutDemande statut = StatutDemande.EN_ATTENTE;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_decision")
    private LocalDateTime dateDecision;

    @Column(name = "motif_transmission")
    private String motifTransmission;

    @Column(name = "motif_decision")
    private String motifDecision;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entree_file_id", nullable = false)
    private EntreeFile entreeFile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "demandeur_id", nullable = false)
    private Utilisateur demandeur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decideur_id")
    private Utilisateur decideur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transmise_par_id")
    private Utilisateur transmisePar;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "taxi_remplacant_id")
    private Taxi taxiRemplacant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_cible_id")
    private FileAttente fileCible;

    @OneToMany(mappedBy = "demande", fetch = FetchType.LAZY)
    private List<Historique> historiques = new ArrayList<>();
}