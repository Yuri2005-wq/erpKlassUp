// dto/Finance/CreerPaiementCommande.java
package org.erpklassup.erpklassup.dto.Finance;

import java.math.BigDecimal;
import java.util.List;

public record CreerPaiementCommande(
        String idEcole,
        String idEleve,
        String idAnnee,
        String idParentPayeur,     // nullable
        BigDecimal montantTotal,
        String modePaiement,       // ModePaiement.name()
        String operateurMobile,    // OperateurMobile.name() ou null
        String referencePaiement,  // nullable
        String encaissePar,        // idUtilisateur caissier
        List<ImputationCommande> imputations
) {}