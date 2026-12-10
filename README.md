# gUFO citation vocabulary

Shared vocabulary for a bibliographic citation record between gUFO specification ontologies. Version 0.1.0-SNAPSHOT.

Ontology IRI: `https://hiltonroscoe.com/ns/gufo/citation#`

Prefix: `cit`

Source file: `ontology/gufo-citation.ttl`. The jar copies that file to `com/hiltonroscoe/gufo/citation/gufo-citation.ttl`. Artifact `com.hiltonroscoe.gufo:gufo-citation`.

The file declares properties only. It contains no classes and no individuals. The vocabulary specializes no published document, legal, or bibliographic class. The released ontology text is CC BY 4.0 (`https://creativecommons.org/licenses/by/4.0/`). The repository `LICENSE` covers the code.

Published bibliographic terms record one edition of the resource that carries the property. This vocabulary records two edition strings: one on the referenced publication, and one on the ontology document that models a publication. A single SPARQL pattern can then see that the cited edition and the modeled edition differ.

## Terms

| Local name | Kind |
|---|---|
| `citedEdition` | datatype property, functional, range `xsd:string`, no domain |
| `modeledBy` | object property, no domain, no range |
| `modeledEdition` | datatype property, functional, range `xsd:string`, no domain |
| `hasSource` | object property, not functional, no domain, no range |
| `sourceDigest` | datatype property, functional, range `xsd:string`, no domain |
| `cachePath` | datatype property, functional, range `xsd:string`, no domain |
| `canonicalUrl` | datatype property, functional, range `xsd:anyURI`, no domain |
| `mediaType` | datatype property, functional, range `xsd:string`, no domain |
| `evaluationCopy` | datatype property, functional, range `xsd:boolean`, no domain |
| `xpathContext` | datatype property, functional, range `xsd:string`, no domain |
| `locator` | annotation property, one string |
| `locatedIn` | annotation property, one IRI |

`citedEdition` is the edition a citing specification names for a referenced publication.

`modeledBy` points from that publication to the ontology document that models a publication. The object is the ontology IRI. The link imports nothing, and it leaves the two edition strings independent.

`modeledEdition` is the edition of the publication that the ontology document models. It is the publication's edition, separate from the ontology's own version.

`hasSource` links a publication individual to one source-copy individual. It is not functional. XML and HTML are two copies. The copy needs no class.

`sourceDigest` is `sha256:` and 64 lowercase hexadecimal digits. Hash the file bytes. Do not normalize newlines.

`cachePath` is a repository-relative path with forward slashes and no `..` segment, such as `references/REC-xml-20081126.xml`.

`canonicalUrl` is omitted unless a GET of that URL returns the hashed bytes. A dated W3C technical-report URL qualifies. An undated latest-version URL does not. An ISO catalogue page does not.

`mediaType` is one of `application/xml`, `application/xhtml+xml`, `text/html`, `text/plain`, or `application/pdf`.

`evaluationCopy` is true on the one copy whose tree locators are evaluated. A locator is legal only when that copy is `application/xml` or `application/xhtml+xml`.

`xpathContext` is one string on the evaluation copy: `prefix=iri` pairs separated by whitespace. Absent means the locator uses no prefixes.

`locator` is one string on a clause individual: `element(ncname)` or `xpath(expression)`. `element()` resolves the NCName against `xml:id`, then against a no-namespace `id` attribute, and does not load a DTD. `xpath()` is one XPath 1.0 expression that returns exactly one element, used only when the section has no id.

`locatedIn` is one IRI on that clause individual: the source copy whose `evaluationCopy` is true.

`locator` and `locatedIn` are annotation properties. A clause manifest may declare those two locally at these IRIs and does not have to import this ontology. `modeledBy` still points at an ontology IRI, not at a source file.

The properties have no domain. The specification ontology keeps its own publication classes and its own ontology-document class. A record that uses the same three edition triples with a class as subject still matches the query below.

## Shape

The edition record is written in the citation-record module of the citing specification. The individuals stay in that repository. This vocabulary does not declare them.

```turtle
@prefix cit: <https://hiltonroscoe.com/ns/gufo/citation#> .

<https://hiltonroscoe.com/ns/gufo/dsssl#isoIec10744>
    cit:citedEdition "1992" ;
    cit:modeledBy <https://hiltonroscoe.com/ns/gufo/hytime#> .

<https://hiltonroscoe.com/ns/gufo/hytime#>
    cit:modeledEdition "1997" .
```

In that record the cited edition is 1992 and the ontology document models 1997. The citation-record module does not `owl:imports` the HyTime ontology.

A source copy is another shape in that same module. The digest below is a placeholder. The specification repository computes it from the committed file. Omit `canonicalUrl` when the URL and the pinned bytes differ.

```turtle
@prefix cit: <https://hiltonroscoe.com/ns/gufo/citation#> .
@prefix xml1: <https://hiltonroscoe.com/ns/gufo/xml#> .

xml1:fifthEdition
    cit:hasSource xml1:recXml , xml1:recHtml .

xml1:recXml
    cit:sourceDigest "sha256:..." ;
    cit:cachePath "references/REC-xml-20081126.xml" ;
    cit:mediaType "application/xml" ;
    cit:evaluationCopy true .

xml1:recHtml
    cit:sourceDigest "sha256:..." ;
    cit:cachePath "references/REC-xml-20081126.html" ;
    cit:mediaType "text/html" ;
    cit:evaluationCopy false .
```

The clause locator sits on the clause individual, not on the domain class. Plain text and PDF have no locator. The NCName is the id of the section element in the evaluation copy. The specification repository reads that id from the file.

```turtle
xml1:Clause-3
    cit:locatedIn xml1:recXml ;
    cit:locator "element(section-id)" .
```

## SPARQL

Load the citation-record graphs together. One pattern matches every specification that uses these IRIs:

```sparql
PREFIX cit: <https://hiltonroscoe.com/ns/gufo/citation#>

SELECT ?publication ?citedEdition ?ontology ?modeledEdition
WHERE {
  ?publication cit:citedEdition ?citedEdition ;
               cit:modeledBy ?ontology .
  ?ontology cit:modeledEdition ?modeledEdition .
}
```

`FILTER ( STR(?citedEdition) != STR(?modeledEdition) )` keeps the rows where the two editions differ. Equal strings are a valid record when the citing specification names the edition the ontology models.

## Use from a specification ontology

Import this ontology from the citation-record module only. A reasoned spine does not `owl:imports` this ontology. The properties are bookkeeping and are not part of the domain T-box. This is the same rule as the coverage vocabulary (`https://hiltonroscoe.com/ns/gufo/coverage#`): the reasoned spine leaves the bookkeeping vocabulary out of its imports.

The citation-record module may import the specification spine. The spine does not import this vocabulary, so these properties stay out of the spine's reasoner. `locator` and `locatedIn` may be declared locally on a clause manifest, the same way a spine declares `cov:clauseNumber` without importing coverage.

Publication classes, a cites property, and `alignsWith` stay in the specification ontology and in gUFO-markup. This vocabulary declares none of them.

## Event-B

Read with `skills/eventb-spec-reading/SKILL.md`. This vocabulary stays in OWL. No Event-B context, machine, coverage registry, or Rodin save is added.

The way in is a coverage leaf's `cov:clauseNumber`, then that clause in the edition under `references/`. This repository has no coverage leaf and no edition under `references/`. A missing leaf uses the closure fallback: collect the classes, in an ontology document under `ontology/`, whose `cov:clauseNumber` equals the clause. `ontology/gufo-citation.ttl` is the only such document. It declares `https://hiltonroscoe.com/ns/gufo/citation#` and imports nothing. It declares no class, so the fallback collects no class. The sentence is `recorded`, and the rationale lists that document IRI: `https://hiltonroscoe.com/ns/gufo/citation#`. The procedure stops there. It writes Camille for a Transition that has passed the conflict check, and no passage reaches that step. There is no machine. The OWL file is the whole formalization, and this repository generates no proof obligations.

`cit:citedEdition`, `cit:modeledBy`, and `cit:modeledEdition` are the citation record in that file. `cit:hasSource`, `cit:sourceDigest`, `cit:cachePath`, `cit:canonicalUrl`, `cit:mediaType`, `cit:evaluationCopy`, and `cit:xpathContext` record a source copy. `cit:locator` and `cit:locatedIn` annotate a clause. None of them is a class. A citation is not an import. The properties have no domain. Individuals that use them stay in the specification repository.

## Build

Java 25. OWL API 5.1.20 and HermiT 1.4.5.519 are test dependencies. The jar has no runtime dependency.

```powershell
.\mvnw.cmd test
```

## CI

GitHub Actions runs the same gate on every pull request and push to `master` (`gate / gate` is the required check). Local: `.\mvnw.cmd test` — identical to what CI runs.
