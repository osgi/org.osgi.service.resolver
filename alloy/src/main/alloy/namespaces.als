/**
 * Namespaces.
 *
 * Spec: https://osgi.github.io/osgi/core/framework.resource.html (6.3 Namespaces)
 *
 * The namespace is the type of a capability and a requirement, they can only
 * match when they are in the same namespace.
 */
module namespaces

/**
 * A namespace is identified by its name, e.g. osgi.identity, osgi.wiring.package
 * or osgi.ee. The API (Capability.getNamespace, Requirement.getNamespace)
 * exposes the namespace only as this string.
 */
sig Namespace {
	name : one String
}

/**
 * The osgi.wiring.* namespaces share rules, e.g. the mandatory directive of
 * their capabilities is part of matching, see resources.als.
 * The Java class is AbstractWiringNamespace.
 */
abstract sig WiringNamespace extends Namespace {}

/**
 * The osgi.wiring.package namespace.
 * Spec: https://osgi.github.io/osgi/core/framework.namespaces.html#framework.namespaces-wiring.package.namespace
 */
one sig PackageNamespace extends WiringNamespace {} {
	name = "osgi.wiring.package"
}

/**
 * The osgi.wiring.bundle namespace.
 * Spec: https://osgi.github.io/osgi/core/framework.namespaces.html#framework.namespaces-wiring.bundle.namespace
 */
one sig BundleNamespace extends WiringNamespace {} {
	name = "osgi.wiring.bundle"
}

/** Two namespaces with the same name are the same namespace. */
fact uniqueName {
	all disj a, b : Namespace | a.name != b.name
}

run example {
	#Namespace > 1
} for 2 Namespace, exactly 3 String
