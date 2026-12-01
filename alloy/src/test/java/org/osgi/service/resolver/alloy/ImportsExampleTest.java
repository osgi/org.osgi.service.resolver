package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class ImportsExampleTest {

	static final AlloyModel MODEL = new AlloyModel("examples/imports");

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void importerResolvesWithExporter() {
		MODEL.assertSatisfiable("importerResolves");
	}

	@Test
	void versionRangeTooHighFails() {
		MODEL.assertUnsatisfiable("tooNewResolves");
	}

	@Test
	void unknownPackageFails() {
		MODEL.assertUnsatisfiable("otherResolves");
	}

	@Test
	void resolvedSetIsNotMinimal() {
		MODEL.assertSatisfiable("unrelatedResolved");
	}
}
