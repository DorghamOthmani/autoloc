package esprit.tn.autoloc.repository;

import esprit.tn.autoloc.domain.CategorieVehicule;
import esprit.tn.autoloc.domain.StatutVehicule;
import esprit.tn.autoloc.domain.Vehicule;
import esprit.tn.autoloc.web.dto.NbVehiculesAgenceDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IVehiculeRepository extends JpaRepository<Vehicule, Long> {

    // K1 — véhicules d'une marque
    List<Vehicule> findByMarque(String marque);

    // K2 — catégorie ET statut
    List<Vehicule> findByCategorieAndStatut(CategorieVehicule categorie, StatutVehicule statut);

    // K3 — tarif entre min et max, trié par tarif croissant
    List<Vehicule> findByTarifJournalierBetweenOrderByTarifJournalierAsc(BigDecimal min, BigDecimal max);

    // K4 — modèle contenant un mot-clé, sans tenir compte de la casse
    List<Vehicule> findByModeleContainingIgnoreCase(String motCle);

    // K5 — catégorie dans une liste
    List<Vehicule> findByCategorieIn(List<CategorieVehicule> categories);

    // K6 — l'immatriculation existe-t-elle déjà ?
    boolean existsByImmatriculation(String immatriculation);

    // K7 — nombre de véhicules dans un statut
    long countByStatut(StatutVehicule statut);

    // K8 — les 3 véhicules les moins chers
    List<Vehicule> findTop3ByOrderByTarifJournalierAsc();

    // K9 — véhicules d'une agence (ton attribut s'appelle idAgence)
    List<Vehicule> findByAgence_IdAgence(Long agenceId);

    // K10 — véhicules sans agence
    List<Vehicule> findByAgenceIsNull();

    // ---------- Étape 7 : jointures JPQL ----------
    // Remarque : Vehicule n'a pas de collections reservations/maintenances (associations
    // unidirectionnelles depuis Reservation et Maintenance). On utilise donc des jointures
    // d'entités "JOIN Reservation r ON r.vehicule = v" au lieu de "JOIN v.reservations r".

    // J1 — véhicules des agences d'une ville
    @Query("SELECT v FROM Vehicule v JOIN v.agence a WHERE a.ville = :ville")
    List<Vehicule> findByVilleAgence(@Param("ville") String ville);

    // J2 — véhicules possédant un équipement donné
    @Query("SELECT DISTINCT v FROM Vehicule v JOIN v.equipements e WHERE e.libelle = :libelle")
    List<Vehicule> findByEquipement(@Param("libelle") String libelle);

    // J3 — véhicules possédant au moins N équipements
    @Query("""
            SELECT v FROM Vehicule v JOIN v.equipements e
            GROUP BY v
            HAVING COUNT(e) >= :n
            """)
    List<Vehicule> findAvecAuMoinsNEquipements(@Param("n") long n);

    // J4 — véhicules déjà réservés par un client (Vehicule -> Reservation -> Client)
    @Query("""
            SELECT DISTINCT v FROM Vehicule v
            JOIN Reservation r ON r.vehicule = v
            JOIN r.client c
            WHERE c.idClient = :clientId
            """)
    List<Vehicule> findReservesParClient(@Param("clientId") Long clientId);

    // J5 — véhicules jamais réservés
    @Query("SELECT v FROM Vehicule v LEFT JOIN Reservation r ON r.vehicule = v WHERE r.idReservation IS NULL")
    List<Vehicule> findJamaisReserves();

    // J6 — véhicules en maintenance à une date (dateFin nulle = maintenance en cours)
    @Query("""
            SELECT DISTINCT v FROM Vehicule v
            JOIN Maintenance m ON m.vehicule = v
            WHERE m.dateDebut <= :date
              AND (m.dateFin IS NULL OR m.dateFin >= :date)
            """)
    List<Vehicule> findEnMaintenanceLe(@Param("date") LocalDate date);

    // J7 — un véhicule avec son agence et ses équipements en une seule requête
    @Query("""
            SELECT v FROM Vehicule v
            LEFT JOIN FETCH v.agence
            LEFT JOIN FETCH v.equipements
            WHERE v.idVehicule = :id
            """)
    Optional<Vehicule> findByIdAvecEquipements(@Param("id") Long id);

    // J8 — nombre de véhicules par agence, directement en DTO
    @Query("""
            SELECT new esprit.tn.autoloc.web.dto.NbVehiculesAgenceDTO(a.nom, COUNT(v))
            FROM Agence a LEFT JOIN a.vehicules v
            GROUP BY a.idAgence, a.nom
            """)
    List<NbVehiculesAgenceDTO> compterParAgence();
}