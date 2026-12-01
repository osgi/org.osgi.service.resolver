package org.osgi.service.resolver.alloy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class ResourcesTest {

	static final AlloyModel	MODEL	= new AlloyModel("resources");

	static final String		SCOPE	= "for 3 Filter, 3 Dictionary, 4 Resource, 4 Capability, 3 Requirement, 4 Namespace, 8 Value, 3 Version, exactly 8 String, 3 Int";

	@AfterAll
	static void allCommandsCovered() {
		MODEL.assertAllCommandsCovered();
	}

	@Test
	void exampleHasInstance() {
		MODEL.assertSatisfiable("example");
	}

	@Test
	void identicalCapabilitiesInOneResourceAreTheSame() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some disj a, b : Capability |
				capabilities.a = capabilities.b and a.namespace = b.namespace
					and a.attributes = b.attributes and a.mandatory = b.mandatory
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void identicalCapabilitiesInDifferentResourcesExist() {
		MODEL.assertSnippetSatisfiable("""
			run { some disj a, b : Capability |
				capabilities.a != capabilities.b and a.namespace = b.namespace
					and a.attributes = b.attributes and a.mandatory = b.mandatory
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void capabilityWithoutAttributesExists() {
		MODEL.assertSnippetSatisfiable("""
			run { some c : Capability | no c.attributes.entries } %s
			""".formatted(SCOPE));
	}

	@Test
	void attributeNameHasOneValue() {
		MODEL.assertSnippetHolds("""
			check { all c : Capability, n : String | lone c.attributes.entries[n] } %s
			""".formatted(SCOPE));
	}

	@Test
	void requirementsAreFoundInTheirResource() {
		MODEL.assertSnippetHolds("""
			check { all q : Requirement | q in requirementsIn[declaringResource[q], q.namespace] } %s
			""".formatted(SCOPE));
	}

	@Test
	void resourceLookupFindsDeclaredCapabilities() {
		MODEL.assertSnippetHolds("""
			check { all c : Capability | c in capabilitiesIn[declaringResource[c], c.namespace] } %s
			""".formatted(SCOPE));
	}

	@Test
	void capabilitiesDifferingInMandatoryAreDistinct() {
		MODEL.assertSnippetSatisfiable("""
			run { some disj a, b : WiringCapability |
				capabilities.a = capabilities.b and a.namespace = b.namespace
					and a.attributes = b.attributes and a.mandatory != b.mandatory
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void identicalRequirementsInOneResourceAreTheSame() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some disj a, b : Requirement |
				requirements.a = requirements.b and a.namespace = b.namespace
					and a.filter = b.filter
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void requirementsDifferingInFilterAreDistinct() {
		MODEL.assertSnippetSatisfiable("""
			run { some disj a, b : Requirement |
				requirements.a = requirements.b and a.namespace = b.namespace and a.filter != b.filter
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void requirementWithoutFilterExists() {
		MODEL.assertSnippetSatisfiable("""
			run { some r : Requirement | no r.filter } %s
			""".formatted(SCOPE));
	}

	@Test
	void capabilityHasExactlyOneResource() {
		MODEL.assertSnippetHolds("""
			check { all c : Capability | one capabilities.c } %s
			""".formatted(SCOPE));
	}

	@Test
	void resourceWithoutCapabilitiesAndRequirementsExists() {
		MODEL.assertSnippetSatisfiable("""
			run { some r : Resource | no r.capabilities and no r.requirements } %s
			""".formatted(SCOPE));
	}

	@Test
	void capabilityOfOtherNamespaceNeverSatisfies() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some c : Capability, r : Requirement | c.namespace.name != r.namespace and satisfies[c, r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void requirementWithoutFilterIsSatisfiedByNamespaceOutsideWiring() {
		MODEL.assertSnippetHolds("""
			check { all c : Capability - WiringCapability, r : Requirement | no r.filter implies (satisfies[c, r] iff c.namespace.name = r.namespace) } %s
			""".formatted(SCOPE));
	}

	@Test
	void filterDecidesWithinNamespace() {
		MODEL.assertSnippetSatisfiable("""
			run { some disj c, d : Capability, r : Requirement | some r.filter
				and c.namespace = d.namespace and c.namespace.name = r.namespace
				and satisfies[c, r] and not satisfies[d, r]
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void wiringNamespacesHaveWiringCapabilities() {
		MODEL.assertSnippetHolds("""
			check { all c : Capability | c.namespace in WiringNamespace iff c in WiringCapability } %s
			""".formatted(SCOPE));
	}

	@Test
	void mandatoryAttributeMustBeUsedInTheFilter() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some c : WiringCapability, r : Requirement |
				satisfies[c, r] and some a : c.mandatory | a not in names[r.filter]
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void wiringCapabilityWithMandatoryCanBeSatisfied() {
		MODEL.assertSnippetSatisfiable("""
			run { some c : WiringCapability, r : Requirement | some c.mandatory and satisfies[c, r] } %s
			""".formatted(SCOPE));
	}

	@Test
	void mandatoryAttributeMustExist() {
		MODEL.assertSnippetHolds("""
			check { all c : WiringCapability, a : c.mandatory | some c.attributes.entries[a] } %s
			""".formatted(SCOPE));
	}

	@Test
	void packageCapabilityHasTheDefinedAttributes() {
		MODEL.assertSnippetHolds("""
			check { all p : PackageCapability | p.attributes.entries.Value =
				"osgi.wiring.package" + "version" + "bundle-symbolic-name" + "bundle-version" } %s
			""".formatted(SCOPE));
	}

	@Test
	void bundleCapabilityHasTheDefinedAttributes() {
		MODEL.assertSnippetHolds("""
			check { all b : BundleCapability | b.attributes.entries.Value = "osgi.wiring.bundle" + "bundle-version" } %s
			""".formatted(SCOPE));
	}

	@Test
	void attributesAreTypedFromTheFields() {
		MODEL.assertSnippetHolds("""
			check { all p : PackageCapability |
				p.attributes.entries["version"].version = p.packageVersion
				and p.attributes.entries["osgi.wiring.package"].string = p.packageName
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void packageCapabilityMatchesFilterOnItsPackage() {
		MODEL.assertSnippetSatisfiable("""
			run { some p : PackageCapability, r : Requirement, f : Equal |
				r.filter = f and f.attribute = "osgi.wiring.package" and f.value = p.attributes.entries["osgi.wiring.package"]
					and p.mandatory = "osgi.wiring.package" and satisfies[p, r]
			} %s
			""".formatted(SCOPE));
	}

	@Test
	void packageRequirementWithoutMandatoryAttributeDoesNotMatch() {
		MODEL.assertSnippetUnsatisfiable("""
			run { some p : PackageCapability, r : Requirement |
				p.mandatory = "bundle-symbolic-name" and r.namespace = "osgi.wiring.package"
					and "bundle-symbolic-name" not in names[r.filter] and satisfies[p, r]
			} %s
			""".formatted(SCOPE));
	}
}
