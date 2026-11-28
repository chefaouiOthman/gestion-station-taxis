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
@Table(name = "chauffeur")
@Getter
@Setter
@NoArgsConstructor
public class Chauffeur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String nom;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String prenom;

    @NotBlank
    @Size(max = 30)
    @Column(name = "carte_professionnelle", nullable = false, length = 30, unique = true)
    private String carteProfessionnelle;

    @Column(nullable = false)
    private boolean actif = true;

    @OneToMany(mappedBy = "chauffeur", fetch = FetchType.LAZY)
    private List<AffectationChauffeur> affectationsChauffeur = new ArrayList<>();

    @OneToMany(mappedBy = "chauffeur", fetch = FetchType.LAZY)
    private List<Depart> departs = new ArrayList<>();

    public String getNomComplet() {
        return prenom + " " + nom;
    }
}