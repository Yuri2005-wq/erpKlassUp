// enums/ModePaiement.java
package org.erpklassup.erpklassup.enums;

public enum ModePaiement {
   ESPECES, VIREMENT, MOBILE_MONEY, CHEQUE;

   public boolean exigeOperateur() { return this == MOBILE_MONEY; }
}