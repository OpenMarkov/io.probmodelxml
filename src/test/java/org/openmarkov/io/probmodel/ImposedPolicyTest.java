/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel;

import java.io.File;
import java.net.URL;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.io.probmodel.reader.PGMXReader_0_2;
import org.openmarkov.io.probmodel.writer.PGMXWriter_0_2;

public class ImposedPolicyTest {

	private String networkTestName = "ImposedPolicy.pgmx";
	
	private String absolutePath;
	
	private String rootPath;
	
	private PGMXWriter_0_2 writer;
	
	private PGMXReader_0_2 reader;
	
	@BeforeAll
    public void setUp() throws Exception {
    	URL url = getClass().getClassLoader ().getResource (networkTestName);
		File file = new File(url.getPath());
		absolutePath = file.getAbsolutePath();
		rootPath = absolutePath.substring(0, absolutePath.length() - networkTestName.length());
		writer = new PGMXWriter_0_2();
		reader = new PGMXReader_0_2();
    }
    
	@Test
	public final void test() throws ParserException {
		String rootPath = 
				absolutePath.substring(0, absolutePath.length() - networkTestName.length());
		String pathAndName = rootPath + networkTestName;
		ProbNet probNet1 = reader.loadProbNet(pathAndName);

		ProbNet imposedPolicyNet = Util.createTrivialID();
	}

}
