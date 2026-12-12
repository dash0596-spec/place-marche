package sn.isep.modele;

import java.time.LocalDateTime;

/** Compte utilisateur (table utilisateur). Le mot de passe n'est JAMAIS stocke en clair (RG-15). */
public class Utilisateur {

    private Long id;
    private String nom;
    private String email;
    private String motDePasseHache;
    private String sel;
    private String telephone;
    private Role role = Role.CLIENT;
    private LocalDateTime dateInscription;

    public Utilisateur() {
    }

    public Utilisateur(String nom, String email, String motDePasseHache, String sel, String telephone) {
        this.nom = nom;
        this.email = email;
        this.motDePasseHache = motDePasseHache;
        this.sel = sel;
        this.telephone = telephone;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMotDePasseHache() { return motDePasseHache; }
    public void setMotDePasseHache(String motDePasseHache) { this.motDePasseHache = motDePasseHache; }

    public String getSel() { return sel; }
    public void setSel(String sel) { this.sel = sel; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public LocalDateTime getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDateTime d) { this.dateInscription = d; }

    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", nom='" + nom + "', email='" + email + "', role=" + role + "}";
    }
}