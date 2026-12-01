package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class NamespacesTest {

	static final AlloyModel	MODEL	= new AlloyModel("namespaces");

	static final String		SCOPE	= "for 3 Namespace, exactly 3 String";

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void everyNamespaceHasOneName() {
		MODEL.assertSnippetHolds("""
			check { all n : Namespace | one n.name } %s
			""".formatted(SCOPE));
	}

	@Test
	void namespacesWithSameNameAreEqual() {
		MODEL.assertSnippetHolds("""
			check { all a, b : Namespace | a.name = b.name implies a = b } %s
			""".formatted(SCOPE));
	}

	@Test
	void packageAndBundleNamespaceAreWiringNamespaces() {
		MODEL.assertSnippetHolds("""
			check { PackageNamespace + BundleNamespace in WiringNamespace and PackageNamespace != BundleNamespace and PackageNamespace.name = "osgi.wiring.package" and BundleNamespace.name = "osgi.wiring.bundle" } %s
			""".formatted(SCOPE));
	}
}
