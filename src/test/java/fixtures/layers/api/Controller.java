package fixtures.layers.api;

import fixtures.layers.infrastructure.Repo;

/** Breaks "api must not access infrastructure". */
public class Controller {
	Repo repo;
}
