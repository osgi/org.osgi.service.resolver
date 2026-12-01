/**
 * Valid results of a resolve operation.
 *
 * A resolve operation takes the resources to resolve and the resolve context
 * and either fails or produces a set of resolved resources with wires. Alloy
 * does not compute the result, it describes when a result is valid, so a
 * resolve operation is the search for an instance in which valid holds.
 * No instance means the resolve fails.
 *
 * Simplifications: all resources to resolve are mandatory and all requirements
 * are mandatory with cardinality single, so there are no optional resources,
 * optional requirements or multiple cardinality.
 *
 * Spec: https://osgi.github.io/osgi/core/service.resolver.html (Resolver)
 * Spec: https://osgi.github.io/osgi/core/framework.resource.html (Wire and declared Resources)
 */
module resolution

open resources
open resolve
open wires

/**
 * The wires and resolved resources are a valid result for resolving the
 * given resources:
 *
 * - every resource to resolve is resolved
 * - every requirement of a resolved resource has exactly one wire
 * - wires only exist for requirements of resolved resources, and their
 *   capability is a candidate of the resolve context
 * - the provider of a wire is resolved as well
 */
pred valid[toResolve, resolved : set Resource] {
	toResolve in resolved
	all res : resolved, r : requirementsOf[res] | one w : Wire | w.requirement = r
	all w : Wire | {
		w.requirer in resolved
		w.provider in resolved
		w.capability in candidateSet[w.requirement]
	}
}

/** The requirements declared by the resource. */
fun requirementsOf[res : Resource] : set Requirement {
	{ r : Requirement | declaringResource[r] = res }
}

run example {
	some res : Resource | valid[res, res + Wire.provider] and some Wire
} for 2 Wire, 3 Filter, 4 Dictionary, 3 Resource, 3 Capability, 2 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int
