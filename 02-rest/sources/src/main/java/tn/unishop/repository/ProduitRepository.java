package tn.unishop.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.unishop.entity.Produit;

import java.util.List;
import java.util.Optional;

/** Repository Spring Data JPA : remplace l'ancien ProduitDAO (JDBC manuel). */
public interface ProduitRepository extends JpaRepository<Produit, Integer> {

    @Query("SELECT p FROM Produit p WHERE p.nom LIKE CONCAT('%', :terme, '%') "
         + "OR p.categorie LIKE CONCAT('%', :terme, '%') ORDER BY p.nom")
    List<Produit> rechercher(@Param("terme") String terme);

    /** Verrouillage pessimiste (SELECT ... FOR UPDATE) pour sécuriser la mise à jour du stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produit p WHERE p.id = :id")
    Optional<Produit> trouverPourMiseAJour(@Param("id") int id);
}
