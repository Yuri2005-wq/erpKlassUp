// dto/Finance/ImputationCommande.java
package org.erpklassup.erpklassup.dto.Finance;

import java.math.BigDecimal;

/** Une imputation demandée. idLigneFacture null = avance (idTypeFrais obligatoire). */
public record ImputationCommande(String idLigneFacture, String idTypeFrais, BigDecimal montant) {}