package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.ensam.gestiontaxis.enums.EtatEntree;
import ma.ensam.gestiontaxis.enums.MotifSortie;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "entree_file")
@Getter
@Setter
@NoArgsConstructor
public class EntreeFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private FileAttente fileAttente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "taxi_id", nullable = false)
    private Taxi taxi;

    @Column(nullable = false)
    private Integer ordre;

    @Column(name = "date_arrivee", nullable = false)
    private LocalDateTime dateArrivee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EtatEntree etat = EtatEntree.EN_ATTENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "motif_sortie", length = 30)
    private MotifSortie motifSortie;

    @Column(name = "date_sortie")
    private LocalDateTime dateSortie;

    @OneToOne(mappedBy = "entreeFile", fetch = FetchType.LAZY)
    private Depart depart;

    @OneToMany(mappedBy = "entreeFile", fetch = FetchType.LAZY)
    private List<Demande> demandes = new ArrayList<>();

    @OneToMany(mappedBy = "entreeFile", fetch = FetchType.LAZY)
    private List<Historique> historiques = new ArrayList<>();
}