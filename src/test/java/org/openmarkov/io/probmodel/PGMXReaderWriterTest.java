/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.io.probmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.potential.canonical.TuningPotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;

public class PGMXReaderWriterTest {

    private String rootPath;
    private PGMXWriter writer;
    private PGMXReader reader;
    
	private String networkTestName = "HPV-model-0.2.0.pgmx";

	@Before
    public void setUp() throws Exception {
    	URL url = getClass().getClassLoader ().getResource (networkTestName);
		File file = new File(url.getPath());
		String absolutePath = file.getAbsolutePath();
		rootPath = absolutePath.substring(0, absolutePath.length() - networkTestName.length());
		writer = new PGMXWriter();
		reader = new PGMXReader();
    }
    
	@Test
	public void readWriteNetwork() {
		ProbNet trivialNet = Util.createTrivialID();
		
		// Write test network
		String testNetworkName =  rootPath +  "test.pgmx";
		try {
			writer.writeProbNet(testNetworkName, trivialNet);
		} catch (WriterException e) {
			System.err.println(e.getMessage());
			System.err.println(e.getStackTrace());
			fail("Can not write network.");
		}
		
		// Read the preceding network
		ProbNet trivialNetRead = null;
		try {
			trivialNetRead = reader.loadProbNet(testNetworkName).getProbNet ();
		} catch (ParserException e) {
			System.err.println(e.getMessage());
			System.err.println(e.getStackTrace());
			fail("Can not read network:" + e.getLocalizedMessage ());
		}
		
		// Compare both networks
		compareNetworks(trivialNet, trivialNetRead);
	}
	
	@Test
	public void readHPVNetwork() { 
		ProbNet probNet1;
		try {
			String pathAndName = rootPath + networkTestName;
			probNet1 = reader.loadProbNet(pathAndName).getProbNet ();
			assertNotNull(probNet1);
			String testNetwork = "/test-" + networkTestName;
			writer.writeProbNet(rootPath +  testNetwork, probNet1);
			ProbNet probNet2 = reader.loadProbNet(rootPath +  testNetwork).getProbNet ();
			compareNetworks(probNet1, probNet2);
		} catch (ParserException e) {
			fail("Parser exception: " + e.getLocalizedMessage());
		} catch (WriterException e) {
			fail("Writer exception: " + e.getLocalizedMessage());
		}
	}
	
	// TODO Mover a ProbNet. Sobrecargar método equals.
	/** Compares to probNets: number of nodes, variables, links and potentials. 
	 * @param probNet1. <code>ProbNet</code>
	 * @param probNet2. <code>ProbNet</code> */
	private void compareNetworks(ProbNet probNet1, ProbNet probNet2) {
		// Compare network type restrictions
		assertEquals(probNet1.getNetworkType(), probNet2.getNetworkType());
		// Compare constraints
		for (PNConstraint constraint2 : probNet2.getConstraints()) {
		    boolean found = true;
		    for (PNConstraint constraint1 : probNet1.getConstraints()) {
		        found |= constraint1.getClass () == constraint2.getClass();
		    }
			assertTrue(found);
		}
		// Compare variables
		// Number of nodes of each node type
		for (NodeType nodeType : NodeType.values()) {
			assertEquals(probNet1.getNumNodes(nodeType), 
					probNet2.getNumNodes(nodeType));
		}
		// Variables
		List<Variable> variables1 = probNet1.getVariables();
		for (Variable variable1 : variables1) {
			String variableName1 = variable1.getName();
			try {
				ProbNode probNode2 = probNet2.getProbNode(variableName1);
				ProbNode probNode1 = probNet1.getProbNode(variable1);
				Node node1 = probNode1.getNode();
				Node node2 = probNode2.getNode();
				// Checks that probNode1 and probNode2 has the same number of 
				// children, siblings and parents.
				assertEquals(node1.getNumChildren(), node2.getNumChildren());
				assertEquals(node1.getNumParents(), node2.getNumParents());
				assertEquals(node1.getNumSiblings(), node2.getNumSiblings());
				// Checks the variable name
				Variable variable2 = probNode2.getVariable();
				assertTrue(variableName1.contentEquals(variable2.getName()));
				assertEquals(probNode1.isAlwaysObserved(),probNode2.isAlwaysObserved());
				// Check that the states are the same
				int numStates1 = variable1.getNumStates();
				assertEquals(numStates1, variable2.getNumStates());
				for (int i = 0; i < numStates1; i++) {
					assertTrue(variable1.getStateName(i).contentEquals(
							variable2.getStateName(i)));
				}
				// checks the links
				assertEquals(node1.getLinks().size(),node2.getLinks().size());
				Iterator<Link> it1= node1.getLinks().iterator();
				Iterator<Link> it2= node2.getLinks().iterator();
				while(it1.hasNext() && it2.hasNext())
				{
					Link link1=(Link) it1.next();
					Link link2= (Link) it2.next();
					 assertEquals(((ProbNode)link1.getNode1().getObject()).getVariable().getName()
							 ,((ProbNode)link2.getNode1().getObject()).getVariable().getName());
					 assertEquals(((ProbNode)link1.getNode2().getObject()).getVariable().getName()
							 ,((ProbNode)link2.getNode2().getObject()).getVariable().getName());
					assertEquals(link1.hasRestrictions(),link2.hasRestrictions());
					assertEquals(link1.hasRevealingConditions(),link2.hasRevealingConditions());
					
				}
				
				// Check that the potentials are the same
				List<Potential> potentials1 = probNode1.getPotentials();
				List<Potential> potentials2 = probNode2.getPotentials();
				int numPotentials1 = potentials1.size();
				assertEquals(numPotentials1, potentials2.size());
				// Until now (24-11-2011) a node has 0 or 1 potentials
				if (numPotentials1 == 1) { 
					assertTrue(equalPotentials(potentials1.get(0), potentials2.get(0)));
				}
			} catch (ProbNodeNotFoundException e) {
				fail("Node " + variableName1 + " not found.");
			}
		}
	}
	
	// TODO Mover este método a Potential. Sobrecargar equals y poner en el comentario que 
	// equals ya NO consiste en comparar la dirección de memoria de dos objetos
	// TODO Cada tipo de potential tiene que tener un método equals y llamar al del padre
	/** Compares potential1 and potential2.
	 * @param potential1. <code>Potential</code>
	 * @param potential2. <code>Potential</code>
	 * @return <code>true</code> if both potentials are equal. */
	private boolean equalPotentials(Potential potential1, Potential potential2) {
		boolean equals = true;
		if (potential1.getPotentialRole() == potential2.getPotentialRole() &&
				potential1.getClass() == potential2.getClass() &&
				potential1.getComment().contentEquals(potential2.getComment()) &&
				potential1.getNumVariables() == potential2.getNumVariables() &&
				potential1.isUtility() == potential2.isUtility()) {
		    List<Variable> variables1 = potential1.getVariables();
		    List<Variable> variables2 = potential2.getVariables();
			int numVariables = variables1.size();
			int i = 0;
			while (i < numVariables && equals) {
				if (!equalVariables(variables1.get(i), variables2.get(i))) {
					equals = false;
				}
				i++;
			}
			// TODO Mover a TablePotential
			if (potential1 instanceof TablePotential && potential2 instanceof TablePotential) {
				double[] values1 = ((TablePotential)potential1).values;
				double[] values2 = ((TablePotential)potential2).values;
				equals = values1.length == values2.length;
				i = 0; 
				while (equals && i < values1.length) {
					equals = values1[i] == values2[i];
					i++;
				}
			}
		}
		return equals;
	}
	
	// TODO Mover este método a Variable. Sobrecargar equals y poner en el comentario que 
	// equals ya NO consiste en comparar la dirección de memoria de dos objetos
	// TODO Cada tipo de variable tiene que tener un método equals y llamar al del padre
	/** Compares variable1 and variable2.
	 * @param variable1. <code>Variable</code>
	 * @param variable2. <code>Variable</code>
	 * @return <code>true</code> if both variables are equal. */
	private boolean equalVariables(Variable variable1, Variable variable2) {
		boolean equals = true;
		// TODO Usar en Variable.equals: if (!super.equals(variableReceived)) {...}
		if (variable1.getVariableType() == variable2.getVariableType() &&
				variable1.isTemporal() == variable2.isTemporal() && 
				variable1.getNumStates() == variable2.getNumStates() &&
				variable1.getBaseName().contentEquals(variable2.getBaseName()) &&
				variable1.getName().contentEquals(variable2.getName())) {
			State[] states1 = variable1.getStates();
			State[] states2 = variable2.getStates();
			int i = 0;
			while (i < states1.length && equals) {
				if (!equalStates(states1[i], states2[i])) {
					equals = false;
				}
				i++;
			}
			if (equals) {
				PartitionedInterval interval1 = variable1.getPartitionedInterval();
				PartitionedInterval interval2 = variable2.getPartitionedInterval();
				
				equals = (interval1 == null &&	interval2 == null) || 
						(interval1 != null && interval2 != null);
				if (equals && interval1 != null) {
					equals = interval1.equals(interval2);
				}
			}
		}
		return equals;
	}

	// TODO Mover este método a State. Sobrecargar equals y poner en el comentario que 
	// equals ya NO consiste en comparar la dirección de memoria de dos objetos
	// TODO Cada tipo de State tiene que tener un método equals y llamar al del padre
	private boolean equalStates(State state1, State state2) {
		return state1.getName().contentEquals(state2.getName());
	}
	
    @Test
    public void iciPotentialsReadingTest() throws ProbNodeNotFoundException {
        
        // Read test network
        String testNetworkName = rootPath +  "/test-ici-reading.pgmx";
        
        ProbNet readProbNet = null;
        try {
            readProbNet = reader.loadProbNet(testNetworkName).getProbNet ();
        } catch (ParserException e) {
			fail("Can not read network:" + e.getLocalizedMessage ());
        }
        
        Assert.assertNotNull(readProbNet);
        Assert.assertEquals(9, readProbNet.getNumNodes());
        Assert.assertEquals(1, readProbNet.getProbNode("I").getNumPotentials());
        Assert.assertTrue(readProbNet.getProbNode("I").getPotentials().get(0) instanceof TuningPotential);
        Assert.assertEquals(1, readProbNet.getProbNode("H").getNumPotentials());
        Assert.assertTrue(readProbNet.getProbNode("H").getPotentials().get(0) instanceof MaxPotential);
    }
    
    @Test
    public void iciPotentialsWritingTest() {
        ProbNet probNet = Util.buildNetWithICI ();
        
        // Write test network
        String testNetworkName = rootPath +  "/test-ici.pgmx";
        try {
            writer.writeProbNet(testNetworkName, probNet);
        } catch (WriterException e) {
			System.err.println(e.getMessage());
            fail("Can not write network.");
        }
        
        // Read the preceding network
        ProbNet readProbNet = null;
        try {
            readProbNet = reader.loadProbNet(testNetworkName).getProbNet ();
        } catch (ParserException e) {
			fail("Can not read network:" + e.getLocalizedMessage ());
        }
        
        // Compare both networks
        compareNetworks(probNet, readProbNet);        
    }
    
    @Test
	public void decisionAnalysisNetTest() {
		ProbNet probNet = createDecisionAnalysisNet();

		// Write test network
		String testNetworkName = rootPath +  "/test-dan.pgmx";
		try {
			writer.writeProbNet(testNetworkName, probNet);
		} catch (WriterException e) {
			System.err.println(e.getMessage());
			fail("Can not write network.");
		}

		// Read the preceding network
		ProbNet readProbNet = null;
		try {
			readProbNet = reader.loadProbNet(testNetworkName).getProbNet();
		} catch (ParserException e) {
			System.err.println(e.getMessage());
			fail("Can not read network:" + e.getLocalizedMessage());
		}

		// Compare both networks
		compareNetworks(probNet, readProbNet);
	}

	private ProbNet createDecisionAnalysisNet() {
		ProbNet probNet = new ProbNet(
				DecisionAnalysisNetworkType.getUniqueInstance());
		probNet.getGraph().makeLinksExplicit(true);

		State[] stateA = new State[] { new State("A1"), new State("A2"),
				new State("A3") };
		State[] stateB = new State[] { new State("B1"), new State("B2") };
		State[] stateC = new State[] { new State("C1"), new State("C2") };
		Variable varA = new Variable("A", stateA);
		Variable varB = new Variable("B", stateB);
		Variable varC = new Variable("C", stateC);
		List<Variable> variables = new ArrayList<Variable>();
		variables.add(varB);
		variables.add(varA);
		variables.add(varC);
		ProbNode nodeA = probNet.addProbNode(varA, NodeType.CHANCE);
		nodeA.setAlwaysObserved (true);
		probNet.addProbNode(varB, NodeType.CHANCE);
		probNet.addProbNode(varC, NodeType.CHANCE);
		ProbNode nodeB = new ProbNode(probNet, varB, NodeType.CHANCE);
		List<Link> links = probNet.getGraph().getLinks();
		links = probNet.getGraph().getLinks();
		TablePotential potential = new TablePotential(variables,
				PotentialRole.CONDITIONAL_PROBABILITY);
		nodeB.addPotential(potential);
		probNet.addPotential(potential);
		links = probNet.getGraph().getLinks();
		for (Link link : links) {
			if (((ProbNode) link.getNode1().getObject()).getVariable().equals(
					varA)) {
				link.initializesRestrictionsPotential();
				link.setCompatibilityValue(stateA[0], stateB[0], 0);
				link.addRevealingState(stateA[0]);

			}
		}

		return probNet;
	}

	@Test
	public void writeOrphanUtility() {
		ProbNet probNet = Util.createTrivialID();
		try {
			probNet.removeProbNode(probNet.getProbNode("A"));
			probNet.removeProbNode(probNet.getProbNode("B"));
			probNet.removeProbNode(probNet.getProbNode("D"));
		} catch (ProbNodeNotFoundException e) {
			e.printStackTrace();
			fail("This can not happen.");
		}
	}

}
