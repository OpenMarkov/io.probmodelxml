/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.writer;

import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.network.*;

import java.util.List;

//import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
//import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;

/**
 * @author mkpalacio
 * @author marias
 * @version 1.0
 */
@FormatType(name = "PGMXWriter",  version = "0.2", extension = "pgmx", description = "OpenMarkov.0.2", role = "Writer")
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