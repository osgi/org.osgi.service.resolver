/**
 * Wires.
 *
 * Spec: https://osgi.github.io/osgi/core/framework.resource.html (Wire and declared Resources)
 * Spec: https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Wire
 *
 * A wire connects a requirement to a capability. The result of a resolve
 * operation is a set of wires, which wires are valid is added in a later step.
 */
module wires

open resolve

/**
 * A wire connects a requirement to a capability and links separately to the
 * resources that require and provide them. These can differ from the declaring
 * resources when the requirement or capability is hosted, which is not modelled
 * yet, so for now the requirer and the provider are the declaring resources.
 */
sig Wire {
	requirement : one Requirement,
	capability : one Capability,
	requirer : one Resource,
	provider : one Resource
} {
	requirer = declaringResource[requirement]
	provider = declaringResource[capability]
}

/**
 * Wires are equal if they have the same capability, requirement, provider and
 * requirer, so there are no two wire atoms for the same connection.
 * Spec: https://osgi.github.io/osgi/core/framework.api.html#org.osgi.resource.Wire.equals-Object-
 */
fact uniqueWires {
	all disj a, b : Wire |
		a.requirement != b.requirement or a.capability != b.capability
		or a.requirer != b.requirer or a.provider != b.provider
}

/**
 * The resolver only wires a requirement to one of the capabilities the resolve
 * context offers for it (findProviders).
 */
pred fromCandidates {
	all w : Wire | w.capability in candidateSet[w.requirement]
}

run example {
	fromCandidates and some Wire
} for 2 Wire, 3 Filter, 4 Dictionary, 3 Resource, 3 Capability, 2 Requirement, 4 Namespace, 6 Value, 3 Version, exactly 8 String, 3 Int
