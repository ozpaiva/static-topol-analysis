package anon.commons.callgraph;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import anon.commons.digraph.Digraph;

/**
 * 
 */
public class CallGraph extends Digraph<Method,Call> {
	
	/**
	 * 
	 * @param match
	 * @return
	 */
	public int getNumOfMethods() {
		return getNumOfNodes();
	}
	
	/**
	 * 
	 * @return
	 */
	public int getNumOfCalls() {
		return getNumOfEdges();
	}
	
	/**
	 * 
	 * @param id
	 * @return
	 */
	public boolean hasMethod(int id) {
		return hasNode(id);
	}
	
	/**
	 * 
	 * @param id
	 * @return
	 */
	public void addMethod(Method m) {
		addNode(m);
	}
	
	/**
	 * 
	 * @return
	 */
	public List<Method> getAllMethods() {
		return getNodes(null);
	}
	
	/**
	 * 
	 * @param match
	 * @return
	 */
	public List<Method> getMethodBySigMatch(String match) {
		return getNodes(
				(Method m) -> {return m.signature.contains(match);}
				);
	}
	
	/**
	 * 
	 * @param match
	 * @return
	 */
	public List<Method> getApplicationMethods() {
		return getNodes(
				(Method m) -> {return "Application".equals(m.classLoader);}
				);
	}

	/**
	 * 
	 * @param match
	 * @return
	 */
	public List<Method> getNonApplicationMethods() {
		return getNodes(
				(Method m) -> {return !"Application".equals(m.classLoader);}
				);
	}
	
	/**
	 * 
	 * @param id
	 * @return
	 */
	public Method getMethodById(int id) {
		return getNodeById(id);
	}

	/**
	 * 
	 * @param id
	 * @return
	 */
	public List<Method> getMethodsByIds(Integer... ids) {
		return getNodesById(ids);
	}
	
	/**
	 * 
	 * @param c
	 */
	public void addCall(Call c) {
		addEdge(c);
	}
	
	/**
	 * 
	 * @param m
	 * @return
	 */
	public List<Method> getMethodsCalledByMethod(Method m) {
		List<Method> r = new ArrayList<Method>();
		
		for (Call c : getOutgoingEdgesFrom(m))
			r.add(c.tgt);
		
		return r;
	}
	
	/**
	 * 
	 * @param m
	 * @return
	 */
	public List<Method> getCallerMethodsOfMethod(Method m) {
		List<Method> r = new ArrayList<Method>();
		
		for (Call c : getIncomingEdgesInto(m))
			r.add(c.src);
		
		return r;
	}
	
	/**
	 * 
	 * @param from
	 * @param to
	 * @return
	 */
	public boolean hasCall(Method from, Method to) {
		return getOutgoingEdge(from, to) != null; 
	}
	
	/**
	 * 
	 * @param from
	 * @param to
	 * @return
	 */
	public Call getCall(Method from, Method to) {
		return getOutgoingEdge(from, to); 
	}
	
	/**
	 * 
	 * @return
	 */
	public CallGraph getFilteredCallGraph() {
		CallGraph c = new CallGraph();
		
		for (Method m : getApplicationMethods()) {
			Method mCopy = c.getMethodById(m.id);
			
			if (mCopy == null) {
				mCopy = m.getTransposedCopy(c);
				c.addMethod(mCopy);
			}
			
			for (Method neighbor : getMethodsCalledByMethod(m)) {
				Method neighborCopy = c.getMethodById(neighbor.id);
				
				if (neighborCopy == null) {
					neighborCopy = neighbor.getTransposedCopy(c);
					c.addMethod(neighborCopy);
				}
				
				c.addCall(new Call(mCopy, neighborCopy));
			}
		}
		
		return c;
	}
	
	/**
	 * 
	 * @param methodsFilePath
	 * @param callsFilePath
	 * @return
	 * @throws IOException
	 */
	public static CallGraph fromCSVFile(
			String methodsFilePath, 
			String callsFilePath) 
	throws IOException 
	{
		CallGraph cg = new CallGraph();
		
		parseMethodsFile(methodsFilePath, cg);
		parseCallsFile(callsFilePath, cg);
		
		return cg;
	}
	
	/**
	 * 
	 * @param filePath
	 * @param cg
	 * @throws IOException
	 */
	private static void parseMethodsFile(
			String filePath,
			CallGraph cg) 
	throws IOException
	{
		BufferedReader br = null;
		try {
			br = new BufferedReader(new FileReader(filePath));

			//Discard first line, who cares (I'm not gonna check anything for now)
			br.readLine();

			for (String line = br.readLine(); line != null; line = br.readLine())
				cg.addNode(methodFromCSVLine(cg,line));
			
			br.close();
		} finally {
			if (br != null) br.close();
		}
	}
	
	/**
	 * 
	 * @param filePath
	 * @param cg
	 * @throws IOException
	 */
	private static void parseCallsFile(
			String filePath,
			CallGraph cg) 
	throws IOException
	{
		BufferedReader br = null;
		try {
			br = new BufferedReader(new FileReader(filePath));
			
			//Discard first line, who cares
			br.readLine();
			
			for (String line = br.readLine(); line != null; line = br.readLine()) {
				String[] splitted = line.split(",");
				
				if (splitted.length != 2)
					throw new IllegalArgumentException("Invalid CSV file");
				
				Method m1 = cg.getNodeById(
						Integer.parseInt(splitted[0].replaceAll(",", ""))
						);
				Method m2 = cg.getNodeById(
						Integer.parseInt(splitted[1])
						);
				
				cg.addEdge(new Call(m1, m2));
			}
		} finally {
			if (br != null) br.close();
		}
	}
	
	/**
	 * 
	 * @param cg
	 * @param line
	 * @return
	 */
	private static Method methodFromCSVLine(
			Digraph<Method,Call> cg, 
			String line) 
	{
		String[] tokens = new String[4];

		int tkCtr = 0;
		int ltCtr = 0;

		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);

			if (i == line.length()-1) {
				if (tkCtr != tokens.length-1 || c == ',')
					throw new IllegalArgumentException("Invalid csv line");

				if  (ltCtr > 1 || (ltCtr == 1 && c != '>'))
					throw new IllegalArgumentException("Invalid csv line");

				sb.append(c);

				tokens[tokens.length-1] = sb.toString();
			} else {
				if (c == ',') {
					if (ltCtr > 0) {
						sb.append(c);
					} else {
						tokens[tkCtr++] = sb.toString();

						if (tkCtr == tokens.length)
							throw new IllegalArgumentException("Invalid csv line");

						sb = new StringBuilder();
					}
				} else {
					if (c == '<') {
						ltCtr++;
					} else if (c == '>') {
						if (ltCtr == 0)
							throw new IllegalArgumentException("Invalid csv line");

						ltCtr--;
					}
					sb.append(c);
				}
			}
		}
		
		return new Method(
				cg,
				Integer.parseInt(tokens[0]), 
				tokens[1], tokens[2], 
				resolvePackageName(tokens[3]), 
				tokens[3]
				);
	}
	
	/**
	 * 
	 * @param methodSignature
	 * @return
	 */
	private static String resolvePackageName(String methodSignature) 
	{
		int secToLastPIndex;
		boolean lastFound = false;
		
		for (secToLastPIndex = methodSignature.length()-1;
				secToLastPIndex >= 0; 
				secToLastPIndex--) {
			char c = methodSignature.charAt(secToLastPIndex);

			if (c == '.') {
				if (!lastFound) {
					lastFound = true;
				} else {
					break;
				}
			}
		}
		
		if (secToLastPIndex > 0)
			return methodSignature.substring(0, secToLastPIndex);
		else
			return "";
	}
	
}
