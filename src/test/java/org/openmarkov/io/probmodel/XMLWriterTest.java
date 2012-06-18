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

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.NotEnoughMemoryException;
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
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.StringsWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.canonical.MinPotential;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

public class XMLWriterTest {

    private String rootPath;
    
	private String networkTestName = "HPV-model-0.2.0.pgmx";

	@Before
    public void setUp() throws Exception {
    	URL url = getClass().getClassLoader ().getResource (networkTestName);
		File file = new File(url.getPath());
		String absolutePath = file.getAbsolutePath();
		rootPath = absolutePath.substring(0, absolutePath.length() - networkTestName.length());
    }
    
	@Test
	public void readWriteNetwork() {
		ProbNet trivialNet = createTrivialID();
		
		// Write test network
		PGMXWriter writer = PGMXWriter.getUniqueInstance();
		String testNetworkName =  rootPath +  "/test.pgmx";
		try {
			writer.writeProbNet(testNetworkName, trivialNet);
		} catch (WriterException e) {
			System.err.println(e.getMessage());
			fail("Can not write network.");
		}
		
		// Read the preceding network
		PGMXReader reader = PGMXReader.getUniqueInstance();
		ProbNet trivialNetRead = null;
		try {
			trivialNetRead = reader.loadProbNet(testNetworkName).getProbNet ();
		} catch (ParserException e) {
			System.err.println(e.getMessage());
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
			probNet1 = PGMXReader.getUniqueInstance().loadProbNet(pathAndName).getProbNet ();
			assertNotNull(probNet1);
			String testNetwork = "/test-" + networkTestName;
			PGMXWriter.getUniqueInstance().
					writeProbNet(rootPath +  testNetwork, probNet1);
			ProbNet probNet2 = PGMXReader.getUniqueInstance().loadProbNet(rootPath +  testNetwork).getProbNet ();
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
		ArrayList<Variable> variables1 = probNet1.getVariables();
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
				assertEquals(variable1.isAlwaysObserved(),variable2.isAlwaysObserved());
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
				ArrayList<Potential> potentials1 = probNode1.getPotentials();
				ArrayList<Potential> potentials2 = probNode2.getPotentials();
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
				potential1.getPotentialType() == potential2.getPotentialType() &&
				potential1.getComment().contentEquals(potential2.getComment()) &&
				potential1.getNumVariables() == potential2.getNumVariables() &&
				potential1.isUtility() == potential2.isUtility()) {
			ArrayList<Variable> variables1 = potential1.getVariables();
			ArrayList<Variable> variables2 = potential2.getVariables();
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
				variable1.isAlwaysObserved() == variable2.isAlwaysObserved() &&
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

	/** Auxiliary method for method writeReadNetwork.
	 * @return An influence diagram with two chance nodes (X and Y), one 
	 * decision (D) and one utility (U). Links: X->Y, Y->D, X->U and D->U.
	 * <code>ProbNet</code> */
	private ProbNet createTrivialID() {
		ProbNet probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());

		// Variables
		Variable X = new Variable("A", 2);
		Variable Y = new Variable("B", 2); 
		Variable D = new Variable("D", 2);
		Variable U = new Variable("U");

		// Create potentials
		// TablePotential X
		ArrayList<Variable> xVariable = new ArrayList<Variable>(1);
		xVariable.add(X);
		TablePotential pX = null;
		try {
			pX = new TablePotential(
					xVariable, PotentialRole.CONDITIONAL_PROBABILITY);
			pX.values[0] = 0.9;  pX.values[1] = 0.1;
		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		// TablePotential YX
		ArrayList<Variable> yxVariables = new ArrayList<Variable>(2);
		yxVariables.add(Y);
		yxVariables.add(X);
		TablePotential pYX = null;
		try {
			pYX = new TablePotential(
					yxVariables, PotentialRole.CONDITIONAL_PROBABILITY);
			pYX.values[0] = 0.2; pYX.values[1] = 0.8; 
			pYX.values[2] = 0.9; pYX.values[3] = 0.1; 
		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		// Utility potential DX
		ArrayList<Variable> dxVariables = new ArrayList<Variable>(2);
		dxVariables.add(D);
		dxVariables.add(X);
		TablePotential pDX = null;
		try {
			pDX = new TablePotential(
					dxVariables, PotentialRole.CONDITIONAL_PROBABILITY);
			pDX.values[0] = 3.0; pDX.values[1] = 1.0; 
			pDX.values[2] = 0.0; pDX.values[3] = 2.0;
			// Set utility potential values:
			pDX.setUtilityVariable(U);
		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		
		// Add potentials. Do not add links because addPotential do it.
		probNet.addPotential(pX);
		probNet.addPotential(pYX);
		probNet.addPotential(pDX);
		
		// Create agents
		StringsWithProperties agents = new StringsWithProperties();
//		agents.put("Agent 1. without properties");
//		agents.put("Agent 2", "Property1", "Value1");
//		probNet.setAgents(agents);
		
		// Create decision criteria
		StringsWithProperties decisionCriteria = new StringsWithProperties();
		agents.put("DecisionCriteria 1. without properties");
		agents.put("DecisionCriteria 2", "Property1", "Value1");
		probNet.setDecisionCriteria2(decisionCriteria);
		
		return probNet;
	}
	
    @Test
    public void iciPotentialsTest() {
        ProbNet probNet = buildNetWithICI ();
        
        // Write test network
        PGMXWriter writer = PGMXWriter.getUniqueInstance();
        String testNetworkName = rootPath +  "/test-ici.pgmx";
        try {
            writer.writeProbNet(testNetworkName, probNet);
        } catch (WriterException e) {
			System.err.println(e.getMessage());
            fail("Can not write network.");
        }
        
        // Read the preceding network
        PGMXReader reader = PGMXReader.getUniqueInstance();
        ProbNet readProbNet = null;
        try {
            readProbNet = reader.loadProbNet(testNetworkName).getProbNet ();
        } catch (ParserException e) {
			fail("Can not read network:" + e.getLocalizedMessage ());
        }
        
        // Compare both networks
        compareNetworks(probNet, readProbNet);        
    }
    
    private ProbNet buildNetWithICI()
    {
        ProbNet probNet = new ProbNet();

        // Variables
        Variable A = new Variable("A", 2);
        Variable B = new Variable("B", 2); 
        Variable C = new Variable("C", 2);

        // Create potentials
        // TablePotential A
        ArrayList<Variable> aVariable = new ArrayList<Variable>(1);
        aVariable.add(A);
        TablePotential pA = null;
        try {
            pA = new TablePotential(
                    aVariable, PotentialRole.CONDITIONAL_PROBABILITY);
            pA.values[0] = 0.9;  pA.values[1] = 0.1;
        } catch (NotEnoughMemoryException e) {
            fail(e.getMessage());
        }
        
        // TablePotential B
        ArrayList<Variable> bVariable = new ArrayList<Variable>(1);
        bVariable.add(B);
        TablePotential pB = null;
        try {
            pB = new TablePotential(
                    aVariable, PotentialRole.CONDITIONAL_PROBABILITY);
            pB.values[0] = 0.8;  pB.values[1] = 0.2;
        } catch (NotEnoughMemoryException e) {
            fail(e.getMessage());
        }
        
        //ICI Potential
        ArrayList<Variable> iciVariables = new ArrayList<Variable>(3);
        iciVariables.add(C);
        iciVariables.add(A);
        iciVariables.add(B);
        
        ICIPotential iciPotential = new MinPotential (iciVariables);
        iciPotential.setNoisyParameters (A, new double[] {0.8, 0.2, 0.1, 0.9});
        iciPotential.setNoisyParameters (B, new double[] {0.7, 0.3, 0.2, 0.8});
        iciPotential.setLeakyParameters (new double[] {0.1, 0.9});
        
        // Add potentials. Do not add links because addPotential does it.
        
        probNet.addPotential(pA);
        probNet.addPotential(pB);
        probNet.addPotential(iciPotential);
        
        return probNet;
    }
    
    @Test
	public void decisionAnalysisNetTest() {
		ProbNet probNet = createDecisionAnalysisNet();

		// Write test network
		PGMXWriter writer = PGMXWriter.getUniqueInstance();
		String testNetworkName = rootPath +  "/test-dan.pgmx";
		try {
			writer.writeProbNet(testNetworkName, probNet);
		} catch (WriterException e) {
			System.err.println(e.getMessage());
			fail("Can not write network.");
		}

		// Read the preceding network
		PGMXReader reader = PGMXReader.getUniqueInstance();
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
		try {
			State[] stateA = new State[] { new State("A1"), new State("A2"),
					new State("A3") };
			State[] stateB = new State[] { new State("B1"), new State("B2") };
			State[] stateC = new State[] { new State("C1"), new State("C2") };
			Variable varA = new Variable("A", stateA);
			varA.setAlwaysObserved(true);
			Variable varB = new Variable("B", stateB);
			Variable varC = new Variable("C", stateC);
			ArrayList<Variable> variables = new ArrayList<Variable>();
			variables.add(varB);
			variables.add(varA);
			variables.add(varC);
			probNet.addVariable(varA, NodeType.CHANCE);
			probNet.addVariable(varB, NodeType.CHANCE);
			probNet.addVariable(varC, NodeType.CHANCE);
			ProbNode nodeB = new ProbNode(probNet, varB, NodeType.CHANCE);
			ArrayList<Link> links = probNet.getGraph().getLinks();
			links = probNet.getGraph().getLinks();
			TablePotential potential = new TablePotential(variables,
					PotentialRole.CONDITIONAL_PROBABILITY);
			nodeB.addPotential(potential);
			probNet.addPotential(potential);
			links = probNet.getGraph().getLinks();
			for (Link link : links) {
				if (((ProbNode) link.getNode1().getObject()).getVariable()
						.equals(varA)) {
					link.initializesRestrictionsPotential();
					link.setCompatibilityValue(stateA[0], stateB[0], 0);
					link.addRevealingState(stateA[0]);
				
				}
			}

		} catch (NotEnoughMemoryException e) {
			fail(e.getMessage());
		}
		return probNet;
	}
	
}
