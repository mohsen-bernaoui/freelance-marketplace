package io.github.mohsenbernaoui.marketplace.subscription;

import org.springframework.data.jpa.repository.JpaRepository;

interface ActivationRepository extends JpaRepository<Activation, String> {
}
