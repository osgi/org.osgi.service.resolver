/**
 * Example: importing packages.
 *
 * One exporter provides package p in version 1.0.0. Three importers require it:
 * one with a matching version range, one with a version that is too high and one
 * with a different package name. The resolve context is well formed and
 * complete, so it offers exactly the capabilities that satisfy a requirement.
 *
 * Only the first importer can be resolved.
 * A fifth resource has no relation to the others.
 */
module examples/imports

open resolution

fun v[a, b, c : Int] : one Version {
	{ x : Version | x.major = a and x.minor = b and x.micro = c }
}

one sig Exporter, Importer, TooNew, Other, Unrelated extends Resource {}

one sig Exported extends PackageCapability {} {
	packageName = "p"
	packageVersion = v[1, 0, 0]
	bundleSymbolicName = "exporter"
	bundleVersion = v[1, 0, 0]
	mandatory = none
}

one sig ImportName, ImportOther extends Equal {} {
	attribute = "osgi.wiring.package"
}

one sig AtLeast1, AtLeast2 extends GreaterEq {} {
	attribute = "version"
}

one sig ImportP, ImportTooNew, ImportOtherName extends And {}

one sig ImportPackage, ImportNew, ImportMissing extends Requirement {} {
	namespace = "osgi.wiring.package"
}

fact scenario {
	Exporter.capabilities = Exported
	no Exporter.requirements
	no Importer.capabilities + TooNew.capabilities + Other.capabilities + Unrelated.capabilities
	no Unrelated.requirements

	ImportName.value = stringValue["p"]
	ImportOther.value = stringValue["q"]
	AtLeast1.value = versionValue[v[1, 0, 0]]
	AtLeast2.value = versionValue[v[2, 0, 0]]
	ImportP.operands = ImportName + AtLeast1
	ImportTooNew.operands = ImportName + AtLeast2
	ImportOtherName.operands = ImportOther + AtLeast1

	Importer.requirements = ImportPackage
	TooNew.requirements = ImportNew
	Other.requirements = ImportMissing
	ImportPackage.filter = ImportP
	ImportNew.filter = ImportTooNew
	ImportMissing.filter = ImportOtherName
}

/** The importer resolves with the exporter and one wire. */
run importerResolves {
	wellFormed and complete and valid[Importer, Importer + Exporter] and #Wire = 1
} for exactly 1 Wire, exactly 5 Resource, exactly 1 Capability, exactly 3 Requirement,
	exactly 7 Filter, 2 Dictionary, 4 Namespace, 5 Value, 2 Version, exactly 8 String, 4 Int

/** A version range no export satisfies, so there is no valid result. */
run tooNewResolves {
	wellFormed and complete and valid[TooNew, Resource]
} for 4 Wire, exactly 5 Resource, exactly 1 Capability, exactly 3 Requirement,
	exactly 7 Filter, 2 Dictionary, 4 Namespace, 5 Value, 2 Version, exactly 8 String, 4 Int

/** A package nobody exports, so there is no valid result. */
run otherResolves {
	wellFormed and complete and valid[Other, Resource]
} for 4 Wire, exactly 5 Resource, exactly 1 Capability, exactly 3 Requirement,
	exactly 7 Filter, 2 Dictionary, 4 Namespace, 5 Value, 2 Version, exactly 8 String, 4 Int

/**
 * The resolved set is not required to be minimal: a resource nobody needs can
 * be part of a valid result.
 */
run unrelatedResolved {
	wellFormed and complete and valid[Importer, Importer + Exporter + Unrelated]
} for 4 Wire, exactly 5 Resource, exactly 1 Capability, exactly 3 Requirement,
	exactly 7 Filter, 2 Dictionary, 4 Namespace, 5 Value, 2 Version, exactly 8 String, 4 Int
