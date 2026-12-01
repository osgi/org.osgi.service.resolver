/**
 * Resources, capabilities and requirements, including the capabilities of the
 * osgi.wiring.package and osgi.wiring.bundle namespaces.
 *
 * Resolution is added in later steps.
 *
 * Spec: https://osgi.github.io/osgi/core/framework.resource.html (6.1 Introduction, 6.2 Resources, 6.3 Namespaces)
 * Spec: https://osgi.github.io/osgi/core/framework.resource.html (6.3.1 Matching)
 */
module resources

open values
open namespaces
open filters

/**
 * A resource declares capabilities and requirements.
 * Resources are distinct by identity (equal content and location in the API).
 */
sig Resource {
	capabilities : set Capability,
	requirements : set Requirement
}

/**
 * A capability lives in a namespace and has attributes, which requirements
 * match with a filter. Attribute names are unique per capability.
 * The directives of a capability are not a map here: the ones that matter for
 * resolving are fields of the capabilities that support them, see
 * WiringCapability and the typed capabilities below.
 * Names are case insensitive in filters, which is ignored for now.
 */
sig Capability {
	namespace : one Namespace,
	attributes : one Dictionary
}

/**
 * A capability in an osgi.wiring.* namespace. These namespaces must support the
 * mandatory directive: the attributes it names have to be used in the filter of
 * a requirement for the capability to match.
 * Spec: https://osgi.github.io/osgi/core/framework.resource.html (6.3.1 Matching)
 */
sig WiringCapability extends Capability {
	mandatory : set String
} {
	namespace in WiringNamespace
	// the spec does not say it, but a mandatory attribute the capability lacks could never match
	mandatory in attributes.entries.Value
}

/** Exactly the capabilities of the osgi.wiring.* namespaces are wiring capabilities. */
fact wiringCapabilities {
	all c : Capability | c.namespace in WiringNamespace iff c in WiringCapability
}

/**
 * A requirement names the namespace of the capabilities it needs (a string, as
 * in Requirement.getNamespace) and optionally a filter on their attributes.
 * Without filter any capability of the namespace can satisfy it.
 * Other attributes and directives are not needed by the resolver, see README.md.
 */
sig Requirement {
	namespace : one String,
	filter : lone Filter
}

/**
 * Every capability and requirement is declared by exactly one resource.
 * The API permits requirements without a resource (e.g. ad-hoc requirements
 * used to query a repository), but the resolver only works with requirements
 * of resources, see README.md.
 */
fact declaredByOneResource {
	all c : Capability | one capabilities.c
	all q : Requirement | one requirements.q
}

/** The resource declaring the capability or requirement. */
fun declaringResource[x : Capability + Requirement] : one Resource {
	capabilities.x + requirements.x
}

/** The capabilities the resource declares in the namespace. */
fun capabilitiesIn[r : Resource, ns : Namespace] : set Capability {
	r.capabilities & namespace.ns
}

/** The requirements the resource declares in the namespace with the given name. */
fun requirementsIn[r : Resource, name : String] : set Requirement {
	r.requirements & namespace.name
}

/**
 * A resource never declares the same capability twice.
 * The API defines capabilities as equal if namespace, directives, attributes
 * and resource are equal, only the mandatory directive is modelled for now. As the resource is part of the equality, capabilities
 * of different resources are never equal, so only duplicates within a resource
 * are excluded here.
 * Spec: https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Capability.equals-Object-
 */
fact uniqueCapabilities {
	all disj a, b : Capability |
		capabilities.a != capabilities.b or a.namespace != b.namespace
		or a.attributes != b.attributes or a.mandatory != b.mandatory
}

/**
 * A resource never declares the same requirement twice, see above.
 * Spec: https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Requirement.equals-Object-
 */
fact uniqueRequirements {
	all disj a, b : Requirement |
		requirements.a != requirements.b or a.namespace != b.namespace
		or a.filter != b.filter
}

/**
 * The capability can satisfy the requirement: they are in the same namespace
 * and the filter of the requirement, if there is one, matches the attributes of
 * the capability. For the osgi.wiring.* namespaces the filter has to use all
 * mandatory attributes of the capability. Other namespaces must not add
 * matching rules.
 */
pred satisfies[c : Capability, r : Requirement] {
	c.namespace.name = r.namespace
	all f : r.filter | c.attributes in f.matches
	c in WiringCapability implies c.mandatory in names[r.filter]
}

/*
 * Capabilities of the osgi.wiring.package and osgi.wiring.bundle namespaces.
 *
 * Spec: https://osgi.github.io/osgi/core/framework.namespaces.html#framework.namespaces-wiring.package.namespace
 * Spec: https://osgi.github.io/osgi/core/framework.namespaces.html#framework.namespaces-wiring.bundle.namespace
 *
 * A capability of these namespaces is described by typed fields, its attributes
 * are derived from them. So a scenario states what a bundle exports and the
 * attribute dictionary that filters match follows.
 */

/** The string value atom for the string, none if there is none. */
fun stringValue[s : String] : lone StringValue {
	string.s
}

/** The version value atom for the version, none if there is none. */
fun versionValue[v : Version] : lone VersionValue {
	version.v
}

/**
 * Common to the osgi.wiring.* namespaces of a bundle: the version of the
 * bundle providing the capability (AbstractWiringNamespace).
 */
abstract sig BundleWiringCapability extends WiringCapability {
	bundleVersion : one Version
}

/**
 * An exported package.
 * Attributes: osgi.wiring.package, version, bundle-symbolic-name, bundle-version,
 * all mandatory in the namespace definition. Further attributes of the
 * Export-Package clause are not modelled yet.
 */
sig PackageCapability extends BundleWiringCapability {
	packageName : one String,
	packageVersion : one Version,
	bundleSymbolicName : one String
} {
	namespace = PackageNamespace
	one stringValue[packageName] and one versionValue[packageVersion]
	one stringValue[bundleSymbolicName] and one versionValue[bundleVersion]
	attributes.entries =
		("osgi.wiring.package" -> stringValue[packageName])
		+ ("version" -> versionValue[packageVersion])
		+ ("bundle-symbolic-name" -> stringValue[bundleSymbolicName])
		+ ("bundle-version" -> versionValue[bundleVersion])
}

/**
 * A bundle that can be required (Require-Bundle).
 * Attributes: osgi.wiring.bundle and bundle-version, both mandatory.
 */
sig BundleCapability extends BundleWiringCapability {
	symbolicName : one String
} {
	namespace = BundleNamespace
	one stringValue[symbolicName] and one versionValue[bundleVersion]
	attributes.entries =
		("osgi.wiring.bundle" -> stringValue[symbolicName])
		+ ("bundle-version" -> versionValue[bundleVersion])
}

run example {
	some p : PackageCapability, r : Requirement | some r.filter and satisfies[p, r]
} for 3 Filter, 4 Dictionary, 3 Resource, 3 Capability, 2 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int
