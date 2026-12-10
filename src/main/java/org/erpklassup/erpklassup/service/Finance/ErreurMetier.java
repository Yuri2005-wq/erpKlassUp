// service/Finance/ErreurMetier.java
package org.erpklassup.erpklassup.service.Finance;

/** Erreur fonctionnelle à afficher telle quelle à l'utilisateur (pas un bug technique). */
public class ErreurMetier extends RuntimeException {
    public ErreurMetier(String message) { super(message); }
}