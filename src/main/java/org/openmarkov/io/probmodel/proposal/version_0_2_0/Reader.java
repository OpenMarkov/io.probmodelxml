package org.openmarkov.io.probmodel.proposal.version_0_2_0;

import java.io.InputStream;

import org.jdom2.Element;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.model.network.ProbNet;

/** 
 * Methods to read a <code>ProbNet</code> or a <code>ProbNetInfo</code> each one with tree different signatures. 
 */
public interface Reader {

	/**
	 * @param netName
	 * @return CHANGE: <code>ProbNet</code> instead a <code>ProbNetInfo</code>. Otherwise, change the method name.
	 * @throws ParserException
	 */
	public ProbNet loadProbNet(String netName) throws ParserException;

	/**
	 * @param file
	 * @param netName
	 * @return CHANGE: <code>ProbNet</code> instead a <code>ProbNetInfo</code>. Otherwise, change the method name.
	 * @throws ParserException
	 */
	public ProbNet loadProbNet(InputStream file, String netName) throws ParserException;

	/**
	 * @param root
	 * @param netName
	 * @return CHANGE: <code>ProbNet</code> instead a <code>ProbNetInfo</code>. Otherwise, change the method name.
	 * @throws ParserException. CHANGE: <code>ParserException</code> instead of <code>PGMXParserException</code> that
	 * should dissapear. 
	 */
	public ProbNet loadProbNet(Element root, String netName) throws ParserException;
	
	/**
	 * @param netName
	 * @return <code>ProbNetInfo</code>
	 * @throws ParserException
	 */
	public ProbNetInfo loadProbNetInfo(String netName) throws ParserException;

	/**
	 * @param file
	 * @param netName
	 * @return <code>ProbNetInfo</code>
	 * @throws ParserException
	 */
	public ProbNetInfo loadProbNetInfo(InputStream file, String netName) throws ParserException;

	/**
	 * @param root
	 * @param netName
	 * @return CHANGE: <code>ProbNetInfo</code>
	 * @throws ParserException. CHANGE: <code>ParserException</code> instead of <code>PGMXParserException</code> that
	 * should dissapear. 
	 */
	public ProbNetInfo loadProbNetInfo(Element root, String netName) throws ParserException;
	
}
