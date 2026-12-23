package tn.unishop.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.unishop.entity.LigneCommande;
import tn.unishop.entity.LigneCommandeId;

public interface LigneCommandeRepository extends JpaRepository<LigneCommande, LigneCommandeId> { }
