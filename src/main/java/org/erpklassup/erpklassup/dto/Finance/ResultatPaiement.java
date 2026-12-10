// dto/Finance/ResultatPaiement.java
package org.erpklassup.erpklassup.dto.Finance;

import org.erpklassup.erpklassup.models.Finance.Paiement;

import java.util.List;

/** Résultat d'un encaissement : le paiement créé + les factures impactées (pour le reçu). */
public record ResultatPaiement(Paiement paiement, List<String> idFacturesImpactees) {}