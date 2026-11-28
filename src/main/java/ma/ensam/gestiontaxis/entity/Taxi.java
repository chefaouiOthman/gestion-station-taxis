package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "taxi")
@Getter
@Setter
@NoArgsConstructor
public class Taxi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 20)
    @Column(nullable = false, length = 20, unique = true)
    private String immatriculation;

    @Min(1)
    @Max(20)
    @Column(nullable = false)
    private int capacite;

    @Column(nullable = false)
    private boolean actif = true;

    @OneToMany(mappedBy = "taxi", fetch = FetchType.LAZY)
    private List<AffectationChauffeur> affectationsChauffeur = new ArrayList<>();

    @OneToMany(mappedBy = "taxi", fetch = FetchType.LAZY)
    private List<EntreeFile> entreesFile = new ArrayList<>();

    @OneToMany(mappedBy = "taxiRemplacant", fetch = FetchType.LAZY)
    private List<Demande> demandesRemplacement = new ArrayList<>();
}