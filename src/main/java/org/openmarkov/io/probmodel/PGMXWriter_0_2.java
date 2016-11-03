/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel;

import org.jdom2.Attribute;
import org.jdom2.CDATA;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.openmarkov.core.exception.NoFindingException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatTypeProbModelXML;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunction;
import org.openmarkov.core.model.network.modelUncertainty.ProbDensFunctionType;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeManager;
import org.openmarkov.core.oopn.*;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;

//import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
//import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;

/**
 * @author mkpalacio
 * @author marias
 * @version 1.0
 */
@FormatTypeProbModelXML(name = "PGMXWriter",  version = "0.2", extension = "pgmx", description = "OpenMarkov.0.2", role = "Writer")
public class PGMXWriter_0_2 extends PGMXWriter implements ProbNetWriter {

	// Attributes
	/** The version format */
	

	/**
	 * @param netName
	 *            = path + network name + extension. <code>String</code>
	 * @param probNet
	 *            . <code>ProbNet</code>
	 */
	public void writeProbNet(String netName, ProbNet probNet) throws WriterException {
		formatVersionNumber= "0.2.0";	
		super.writeProbNet(netName,probNet);
	}

	/**
	 * @param netName
	 *            = path + network name + extension.
	 * @param probNet
	 *            . <code>ProbNet</code> <code>String</code>
	 * @param evidences
	 *            list of evidence cases. <code>ArrayList</code> of
	 *            <code>EvidenceCase</code>
	 */
	public void writeProbNet(String netName, ProbNet probNet, List<EvidenceCase> evidences) throws WriterException {
		formatVersionNumber= "0.2.0";
		super.writeProbNet(netName, probNet, evidences);
	}

	}