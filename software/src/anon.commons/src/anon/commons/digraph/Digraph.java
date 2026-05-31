package anon.commons.digraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 
 * @param <N>
 * @param <E>
 */
public class Digraph<N extends Node, E extends Edge<N>> {
	
	/**
	 * Map of nodeids to node elements
	 */
	private Map<Integer,N> nodesMap = new HashMap<Integer,N>();
	
	/**
	 * Indexes of nodeids to outgoing edges
	 */
	private Map<Integer,List<E>> outEdgesMap = new HashMap<Integer,List<E>>();
	
	/**
	 * Indexes of nodeids to incoming edges
	 */
	private Map<Integer,List<E>> incEdgesMap = new HashMap<Integer,List<E>>();
	
	/**
	 * 
	 * @return
	 */
	protected int getNumOfNodes() {
		return nodesMap.size();
	}
	
	/**
	 * 
	 * @return
	 */
	protected int getNumOfEdges() {
		int result = 0;
		
		for (Integer idx : outEdgesMap.keySet())
			result += outEdgesMap.get(idx).size();
		
		return result;
	}
	
	/**
	 * 
	 * @param n
	 */
	protected void addNode(N n) {
		assert n != null;
		assert n.getGraphInstance() == null;
		
		if (nodesMap.containsKey(n.id))
			throw new IllegalArgumentException("Double insertion of node " + n.id);
		
		n.dig = this;
		
		nodesMap.put(n.id, n);
	}	
	
	/**
	 * 
	 * @param id
	 * @return
	 */
	protected boolean hasNode(int id) {
		return nodesMap.containsKey(id);
	}
	
	/**
	 * 
	 * @param id
	 * @return
	 */
	protected N getNodeById(int id) {
		List<N> ns = getNodesById(id);
		
		if (ns.size() > 0)
			return ns.get(0);
		else 
			return null;
	}
	
	/**
	 * 
	 * @param ids
	 * @return
	 */
	protected List<N> getNodesById(Integer... ids) {
		assert ids != null;
		
		List<N> result = new ArrayList<N>();
		
		for (Integer id : ids) {
			if (id == null)
				throw new IllegalArgumentException("null id");
			
			if (nodesMap.containsKey(id))
				result.add(nodesMap.get(id));
		}
		
		return result;
	}
	
	/**
	 * 
	 * @param filter
	 * @return
	 */
	protected List<N> getNodes(NodeSelectionFilter<N> filter) {
		List<N> result = new ArrayList<N>();
		
		for (Integer k : nodesMap.keySet()) {
			N n = nodesMap.get(k);
			
			if (filter == null || filter.shouldInclude(n))
				result.add(n);
		}
		
		return result;
	}
	
	/**
	 * 
	 * @param srcId
	 * @param tgtId
	 * @return
	 */
	protected boolean hasEdge(int srcId, int tgtId) {
		N src = getNodeById(srcId);
		N tgt = getNodeById(tgtId);
		
		return (src != null && tgt != null) &&
				(getOutgoingEdge(src, tgt) != null);
	}
	
	/**
	 * 
	 * @param e
	 */
	protected void addEdge(E e) {
		assert e != null;
		assert e.getGraphInstance() == null; 
		
		assertNodeSane(e.src);
		assertNodeSane(e.tgt);
		
		if (getOutgoingEdge(e.src, e.tgt) != null) 
			throw new IllegalArgumentException(
					"Edge duplication: " + e.src.id + "," + e.tgt.id
					);
		
		e.dig = this;
		
		getOutgoingEdgesFrom(e.src).add(e);
		getIncomingEdgesInto(e.tgt).add(e);
	}
	
	/**
	 * 
	 * @param src
	 * @param tgt
	 * @return
	 */
	protected E getOutgoingEdge(N src, N tgt) {
		assertNodeSane(tgt);
		
		List<E> outEdges = getOutgoingEdgesFrom(src);
		
		E result = null;
		
		if (outEdges != null)
			for (E e : outEdges)
				if (tgt.id == e.tgt.id) {
					result = e;
					break;
				}
		
		return result;		
	}
	
	/**
	 * 
	 * @param tgt
	 * @param src
	 * @return
	 */
	protected E getIncomingEdge(N tgt, N src) {
		assertNodeSane(src);
		
		List<E> incEdges = getIncomingEdgesInto(tgt);

		E result = null;
		
		for (E e : incEdges)
			if (tgt.id == e.tgt.id) {
				result = e;
				break;
			}
		
		return result;
	}
	
	/**
	 * 
	 * @param n
	 * @return
	 */
	protected List<E> getOutgoingEdgesFrom(N n) {
		assertNodeSane(n);

		if (!outEdgesMap.containsKey(n.id))
			outEdgesMap.put(n.id, new ArrayList<E>());
		
		return outEdgesMap.get(n.id);
	}
	
	/**
	 * 
	 * @param n
	 * @return
	 */
	protected List<E> getIncomingEdgesInto(N n) {
		assertNodeSane(n);
		
		if (!incEdgesMap.containsKey(n.id))
			incEdgesMap.put(n.id, new ArrayList<E>());
		
		return incEdgesMap.get(n.id);
	}
	
	/**
	 * 
	 * @param n
	 */
	private void assertNodeSane(N n) {
		assert n != null;
		assert n.getGraphInstance() == this;
		assert nodesMap.containsKey(n.id);
	}
	
}
