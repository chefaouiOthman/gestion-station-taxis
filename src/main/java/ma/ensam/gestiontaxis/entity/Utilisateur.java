package ma.ensam.gestiontaxis.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.ensam.gestiontaxis.enums.Role;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "utilisateur")
@Getter
@Setter
@NoArgsConstructor
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 50, unique = true)
    private String login;

    @Column(name = "mot_de_passe", nullable = false, length = 100)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    @Column(nullable = false)
    private boolean actif = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "secteur_id")
    private Secteur secteur;

    @OneToMany(mappedBy = "demandeur", fetch = FetchType.LAZY)
    private List<Demande> demandesCreees = new ArrayList<>();

    @OneToMany(mappedBy = "decideur", fetch = FetchType.LAZY)
    private List<Demande> demandesDecidees = new ArrayList<>();

    @OneToMany(mappedBy = "transmisePar", fetch = FetchType.LAZY)
    private List<Demande> demandesTransmises = new ArrayList<>();

    @OneToMany(mappedBy = "utilisateur", fetch = FetchType.LAZY)
    private List<Historique> historiques = new ArrayList<>();
}