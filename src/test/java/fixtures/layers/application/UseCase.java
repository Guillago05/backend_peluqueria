package fixtures.layers.application;

import fixtures.layers.api.Controller;

/** Breaks "application must not depend on api". */
public class UseCase {
	Controller controller;
}
