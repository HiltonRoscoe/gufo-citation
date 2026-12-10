package com.hiltonroscoe.gufo.citation;

import org.junit.jupiter.api.Test;
import org.semanticweb.HermiT.ReasonerFactory;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.AxiomType;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.OWLDataProperty;
import org.semanticweb.owlapi.model.OWLDatatype;
import org.semanticweb.owlapi.model.OWLEntity;
import org.semanticweb.owlapi.model.OWLNamedIndividual;
import org.semanticweb.owlapi.model.OWLObjectProperty;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.profiles.OWL2DLProfile;
import org.semanticweb.owlapi.reasoner.OWLReasoner;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CitationVocabularyTest {

    private static final String NS = "https://hiltonroscoe.com/ns/gufo/citation#";
    private static final Path SOURCE = Path.of("ontology/gufo-citation.ttl");
    private static final String SPINE_RULE =
            "A reasoned spine does not owl:imports this ontology.";

    @Test
    void vocabularyIsOwl2DlWithTheCitationProperties() throws Exception {
        OWLOntology ontology = load(SOURCE);

        assertEquals(NS, ontology.getOntologyID().getOntologyIRI().orElseThrow().toString());
        assertTrue(ontology.getDirectImportsDocuments().isEmpty());
        assertTrue(ontology.getIndividualsInSignature().isEmpty());
        assertEquals(0, ontology.getAxiomCount(AxiomType.CLASS_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.OBJECT_PROPERTY_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.DATA_PROPERTY_ASSERTION));
        assertEquals(0, ontology.getAxiomCount(AxiomType.SUBCLASS_OF));
        assertTrue(ontology.getClassesInSignature().isEmpty());

        for (OWLEntity entity : ontology.getSignature()) {
            String iri = entity.getIRI().toString();
            assertFalse(iri.contains("gufo/markup"), iri);
            assertFalse(iri.contains("purl.org/spar"), iri);
            assertFalse(iri.contains("purl.org/ontology/bibo"), iri);
        }

        var profile = new OWL2DLProfile().checkOntology(ontology).getViolations().stream()
                .map(Object::toString)
                .toList();
        assertTrue(profile.isEmpty(), String.join("\n", profile));

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertTrue(reasoner.isConsistent());
            var unsatisfiable = reasoner.getUnsatisfiableClasses().getEntities().stream()
                    .filter(c -> !c.isOWLNothing())
                    .map(c -> c.getIRI().toString())
                    .toList();
            assertTrue(unsatisfiable.isEmpty(), unsatisfiable.toString());
        } finally {
            reasoner.dispose();
        }

        assertEquals(Set.of(), locals(ontology.getClassesInSignature()));
        assertEquals(Set.of("locatedIn", "locator"),
                locals(ontology.getAnnotationPropertiesInSignature()));
        assertEquals(Set.of("hasSource", "modeledBy"),
                locals(ontology.getObjectPropertiesInSignature()));
        assertEquals(Set.of(
                        "cachePath",
                        "canonicalUrl",
                        "citedEdition",
                        "evaluationCopy",
                        "mediaType",
                        "modeledEdition",
                        "sourceDigest",
                        "xpathContext"),
                locals(ontology.getDataPropertiesInSignature()));

        var dataFactory = ontology.getOWLOntologyManager().getOWLDataFactory();
        OWLDatatype string = dataFactory.getStringOWLDatatype();
        OWLDatatype anyUri = dataFactory.getOWLDatatype(
                IRI.create("http://www.w3.org/2001/XMLSchema#anyURI"));
        OWLDatatype bool = dataFactory.getBooleanOWLDatatype();
        for (String local : Set.of(
                "citedEdition", "modeledEdition", "sourceDigest", "cachePath", "mediaType", "xpathContext")) {
            assertFunctionalData(ontology, local, string);
        }
        assertFunctionalData(ontology, "canonicalUrl", anyUri);
        assertFunctionalData(ontology, "evaluationCopy", bool);

        OWLObjectProperty modeledBy = dataFactory.getOWLObjectProperty(IRI.create(NS + "modeledBy"));
        assertTrue(ontology.getObjectPropertyDomainAxioms(modeledBy).isEmpty());
        assertTrue(ontology.getObjectPropertyRangeAxioms(modeledBy).isEmpty());
        assertTrue(ontology.getFunctionalObjectPropertyAxioms(modeledBy).isEmpty());

        OWLObjectProperty hasSource = dataFactory.getOWLObjectProperty(IRI.create(NS + "hasSource"));
        assertTrue(ontology.getObjectPropertyDomainAxioms(hasSource).isEmpty());
        assertTrue(ontology.getObjectPropertyRangeAxioms(hasSource).isEmpty());
        assertTrue(ontology.getFunctionalObjectPropertyAxioms(hasSource).isEmpty());
        assertTrue(comment(ontology, hasSource.getIRI()).contains("Not functional"));
        assertTrue(comment(ontology, IRI.create(NS + "sourceDigest")).contains("sha256:"));
        assertTrue(comment(ontology, IRI.create(NS + "sourceDigest")).contains("Do not normalize newlines."));
        assertTrue(comment(ontology, IRI.create(NS + "locator")).contains("element(ncname)"));
        assertTrue(comment(ontology, IRI.create(NS + "locator")).contains("xpath(expression)"));
        assertTrue(comment(ontology, IRI.create(NS + "locatedIn")).contains("evaluationCopy"));
        String ontologyComment = ontology.getAnnotations().stream()
                .filter(annotation -> annotation.getProperty().isComment())
                .map(annotation -> annotation.getValue().asLiteral().orElseThrow().getLiteral())
                .collect(Collectors.joining("\n"));
        assertTrue(ontologyComment.contains(SPINE_RULE), ontologyComment);
        assertTrue(comment(ontology, modeledBy.getIRI()).contains("The link imports nothing."));
    }

    @Test
    void citedEditionAndModeledEditionCanDiffer() throws Exception {
        OWLOntology ontology = load(SOURCE);
        Sample sample = addSample(ontology, "1992", "1997");

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertTrue(reasoner.isConsistent());
            assertEquals(Set.of("1992"), strings(reasoner, sample.citedEdition(), sample.publication()));
            assertEquals(Set.of(sample.ontologyDoc()),
                    reasoner.getObjectPropertyValues(sample.publication(), sample.modeledBy()).getFlattened());
            assertEquals(Set.of("1997"), strings(reasoner, sample.modeledEdition(), sample.ontologyDoc()));
        } finally {
            reasoner.dispose();
        }
    }

    @Test
    void twoCitedEditionsOnOnePublicationAreInconsistent() throws Exception {
        OWLOntology ontology = load(SOURCE);
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        var dataFactory = manager.getOWLDataFactory();
        OWLNamedIndividual publication =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/publication"));
        OWLDataProperty citedEdition = dataFactory.getOWLDataProperty(IRI.create(NS + "citedEdition"));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                citedEdition, publication, "1992"));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                citedEdition, publication, "1997"));

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertFalse(reasoner.isConsistent());
        } finally {
            reasoner.dispose();
        }
    }

    @Test
    void twoSourceCopiesOnOnePublicationAreConsistent() throws Exception {
        OWLOntology ontology = load(SOURCE);
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        var dataFactory = manager.getOWLDataFactory();
        OWLNamedIndividual publication =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/publication"));
        OWLNamedIndividual xml =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/rec-xml"));
        OWLNamedIndividual html =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/rec-html"));
        OWLObjectProperty hasSource = dataFactory.getOWLObjectProperty(IRI.create(NS + "hasSource"));
        manager.addAxiom(ontology, dataFactory.getOWLObjectPropertyAssertionAxiom(
                hasSource, publication, xml));
        manager.addAxiom(ontology, dataFactory.getOWLObjectPropertyAssertionAxiom(
                hasSource, publication, html));

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertTrue(reasoner.isConsistent());
            assertEquals(Set.of(xml, html),
                    reasoner.getObjectPropertyValues(publication, hasSource).getFlattened());
        } finally {
            reasoner.dispose();
        }
    }

    @Test
    void twoSourceDigestsOnOneCopyAreInconsistent() throws Exception {
        OWLOntology ontology = load(SOURCE);
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        var dataFactory = manager.getOWLDataFactory();
        OWLNamedIndividual copy =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/rec-xml"));
        OWLDataProperty sourceDigest = dataFactory.getOWLDataProperty(IRI.create(NS + "sourceDigest"));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                sourceDigest,
                copy,
                "sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                sourceDigest,
                copy,
                "sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"));

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertFalse(reasoner.isConsistent());
        } finally {
            reasoner.dispose();
        }
    }

    @Test
    void twoEvaluationFlagsOnOneCopyAreInconsistent() throws Exception {
        OWLOntology ontology = load(SOURCE);
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        var dataFactory = manager.getOWLDataFactory();
        OWLNamedIndividual copy =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/rec-xml"));
        OWLDataProperty evaluationCopy =
                dataFactory.getOWLDataProperty(IRI.create(NS + "evaluationCopy"));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                evaluationCopy, copy, dataFactory.getOWLLiteral(true)));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                evaluationCopy, copy, dataFactory.getOWLLiteral(false)));

        OWLReasoner reasoner = new ReasonerFactory().createReasoner(ontology);
        try {
            assertFalse(reasoner.isConsistent());
        } finally {
            reasoner.dispose();
        }
    }

    @Test
    void packagedCopyMatchesTheSourceFile() throws Exception {
        byte[] source = Files.readAllBytes(SOURCE);
        byte[] packaged;
        try (InputStream in = CitationVocabularyTest.class.getResourceAsStream(
                "/com/hiltonroscoe/gufo/citation/gufo-citation.ttl")) {
            assertNotNull(in);
            packaged = in.readAllBytes();
        }
        assertArrayEquals(source, packaged);

        OWLOntology ontology = load(SOURCE);
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
        OWLOntology fromClasspath = manager.loadOntologyFromOntologyDocument(
                new java.io.ByteArrayInputStream(packaged));
        assertEquals(
                ontology.getOntologyID().getOntologyIRI().orElseThrow(),
                fromClasspath.getOntologyID().getOntologyIRI().orElseThrow());
        assertEquals(ontology.getAxiomCount(), fromClasspath.getAxiomCount());
    }

    private static Sample addSample(OWLOntology ontology, String cited, String modeled) {
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        var dataFactory = manager.getOWLDataFactory();
        OWLNamedIndividual publication =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/publication"));
        OWLNamedIndividual ontologyDoc =
                dataFactory.getOWLNamedIndividual(IRI.create("https://example.test/ontology"));
        OWLDataProperty citedEdition = dataFactory.getOWLDataProperty(IRI.create(NS + "citedEdition"));
        OWLObjectProperty modeledBy = dataFactory.getOWLObjectProperty(IRI.create(NS + "modeledBy"));
        OWLDataProperty modeledEdition = dataFactory.getOWLDataProperty(IRI.create(NS + "modeledEdition"));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                citedEdition, publication, cited));
        manager.addAxiom(ontology, dataFactory.getOWLObjectPropertyAssertionAxiom(
                modeledBy, publication, ontologyDoc));
        manager.addAxiom(ontology, dataFactory.getOWLDataPropertyAssertionAxiom(
                modeledEdition, ontologyDoc, modeled));
        return new Sample(publication, ontologyDoc, citedEdition, modeledBy, modeledEdition);
    }

    private record Sample(
            OWLNamedIndividual publication,
            OWLNamedIndividual ontologyDoc,
            OWLDataProperty citedEdition,
            OWLObjectProperty modeledBy,
            OWLDataProperty modeledEdition) {
    }

    private static Set<String> strings(OWLReasoner reasoner, OWLDataProperty property, OWLNamedIndividual subject) {
        return reasoner.getDataPropertyValues(subject, property).stream()
                .map(literal -> literal.getLiteral())
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static OWLOntology load(Path path) throws Exception {
        return OWLManager.createOWLOntologyManager().loadOntologyFromOntologyDocument(path.toFile());
    }

    private static void assertFunctionalData(OWLOntology ontology, String local, OWLDatatype range) {
        var dataFactory = ontology.getOWLOntologyManager().getOWLDataFactory();
        OWLDataProperty property = dataFactory.getOWLDataProperty(IRI.create(NS + local));
        assertTrue(ontology.getDataPropertyDomainAxioms(property).isEmpty(), local);
        assertEquals(1, ontology.getDataPropertyRangeAxioms(property).size(), local);
        assertTrue(ontology.getDataPropertyRangeAxioms(property).stream()
                .anyMatch(axiom -> axiom.getRange().equals(range)), local);
        assertTrue(ontology.getFunctionalDataPropertyAxioms(property).stream()
                .anyMatch(axiom -> axiom.getProperty().equals(property)), local);
    }

    private static Set<String> locals(Set<? extends OWLEntity> entities) {
        return entities.stream()
                .map(entity -> entity.getIRI().toString())
                .filter(iri -> iri.startsWith(NS))
                .map(iri -> iri.substring(NS.length()))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String comment(OWLOntology ontology, IRI subject) {
        return ontology.getAnnotationAssertionAxioms(subject).stream()
                .filter(axiom -> axiom.getProperty().isComment())
                .map(axiom -> axiom.getValue().asLiteral().orElseThrow().getLiteral())
                .collect(Collectors.joining("\n"));
    }
}
