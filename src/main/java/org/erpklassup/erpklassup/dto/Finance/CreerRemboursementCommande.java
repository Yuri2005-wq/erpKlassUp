// dto/Finance/CreerRemboursementCommande.java
package org.erpklassup.erpklassup.dto.Finance;

import java.math.BigDecimal;

public record CreerRemboursementCommande(
        String idEcole,
        String idPaiementOrigine,
        BigDecimal montant,
        String modeRemboursement,   // ModePaiement.name()
        String motif,
        String accordePar           // idUtilisateur qui autorise
) {}