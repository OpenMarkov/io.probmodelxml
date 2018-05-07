/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.writer;

import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author mkpalacio
 * @author marias
 * @version 1.0
 */
@FormatType(name = "PGMXWriter0_2",  version = "0.2", extension = "pgmx", description = "OpenMarkov.0.2", role = "Writer")
public class PGMXWriter_0_2 extends PGMXWriter implements ProbNetWriter {

	// Constructor
	public PGMXWriter_0_2() {
		formatVersionNumber= "0.2.0";
	}
	/**
	 * @param netName = path + network name + extension <code>String</code>
	 * @param probNet <code>ProbNet</code>
	 */
	public void writeProbNet(String netName, ProbNet probNet) throws WriterException {
		writeProbNet(netName, probNet, null);
	}

	/**
	 * @param netName = path + network name + extension.
	 * @param probNet <code>ProbNet</code> <code>String</code>
	 * @param evidences list of evidence cases. <code>ArrayList</code> of <code>EvidenceCase</code>
	 */
	public void writeProbNet(String netName, ProbNet probNet, List<EvidenceCase> evidences) throws WriterException {
		UtilParameters.manageParametersWriter(netName, probNet);

			Element root = new Element("ProbModelXML");
			root.setAttribute(XMLAttributes.FORMAT_VERSION.toString(), formatVersionNumber.toString());
			try {
				writeXMLProbNet(probNet, root);
				writeInferenceOptions(probNet, root);
				writePolicies(probNet, root);
				writeEvidence(probNet, evidences, root);
				Document document = new Document(root);
				XMLOutputter xmlOutputter = new XMLOutputter(Format.getPrettyFormat());
				FileOutputStream out;
				try {
					out = new FileOutputStream(netName);
				} catch (FileNotFoundException e) {
					throw new WriterException("Can not create: " + netName + " file.");
				}
				try {
					xmlOutputter.output(document, out);
					out.flush();
					out.close();
				} catch (IOException e) {
					throw new WriterException("General Input/Output error writing: " + netName + ".");
				}
			} catch (Exception e) {
				e.printStackTrace();
				throw new WriterException(e.getMessage());
			}
	}

}