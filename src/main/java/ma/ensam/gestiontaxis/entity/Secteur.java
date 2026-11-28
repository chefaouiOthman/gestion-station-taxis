package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "secteur")
@Getter
@Setter
@NoArgsConstructor
public class Secteur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false)
    private boolean actif = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @OneToMany(mappedBy = "secteur", fetch = FetchType.LAZY)
    private List<FileAttente> filesAttente = new ArrayList<>();

    @OneToMany(mappedBy = "secteur", fetch = FetchType.LAZY)
    private List<Utilisateur> utilisateurs = new ArrayList<>();

    @OneToMany(mappedBy = "secteur", fetch = FetchType.LAZY)
    private List<Historique> historiques = new ArrayList<>();
}