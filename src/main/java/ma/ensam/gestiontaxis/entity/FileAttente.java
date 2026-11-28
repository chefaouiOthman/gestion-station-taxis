package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "file_attente")
@Getter
@Setter
@NoArgsConstructor
public class FileAttente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String destination;

    @Column(nullable = false)
    private boolean actif = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "secteur_id", nullable = false)
    private Secteur secteur;

    @OneToMany(mappedBy = "fileAttente", fetch = FetchType.LAZY)
    private List<EntreeFile> entreesFile = new ArrayList<>();

    @OneToMany(mappedBy = "fileCible", fetch = FetchType.LAZY)
    private List<Demande> demandesCibles = new ArrayList<>();
}