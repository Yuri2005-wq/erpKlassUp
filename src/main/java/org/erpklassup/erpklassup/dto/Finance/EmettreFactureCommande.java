// dto/Finance/EmettreFactureCommande.java
package org.erpklassup.erpklassup.dto.Finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EmettreFactureCommande(
        String idEcole,
        String idEleve,
        String idAnnee,
        String idInscription,     // nullable
        LocalDate dateEmission,
        LocalDate dateEcheance,   // nullable
        BigDecimal montantRemise, // 0 si aucune
        String motifRemise,       // nullable
        String emisPar,
        List<LigneFactureCommande> lignes
) {}