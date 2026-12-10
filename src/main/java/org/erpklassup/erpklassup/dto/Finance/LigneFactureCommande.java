// dto/Finance/LigneFactureCommande.java
package org.erpklassup.erpklassup.dto.Finance;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LigneFactureCommande(
        String idTypeFrais,
        String libelle,
        BigDecimal montant,
        LocalDate dateEcheance
) {}