package fixtures.layers.domain;

import fixtures.layers.infrastructure.Repo;
import org.springframework.web.bind.annotation.RestController;

/** Breaks "domain must not depend on other layers" and "domain must not use Spring Web". */
public class Entity {
	Repo repo;
	RestController annotation;
}
