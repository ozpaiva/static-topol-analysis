package anon.commons.digraph;

import java.util.HashSet;
import java.util.Set;

/**
 * 
 * @param <N>
 * @param <E>
 */
public class DigraphVisitor
<N extends Node, E extends Edge<N>> 
{

	/**
	 * 
	 */
	private DigraphVisitorListener<N,E> listener;
	
	/**
	 * 
	 */
	private Digraph<N,E> dg;
	
	/**
	 * 
	 */
	private boolean execd;
	
	/**
	 * 
	 */
	private Set<N> visitedNodes;
	
	/**
	 * 
	 * @param g
	 * @param listener
	 */
	public DigraphVisitor(
			Digraph<N,E> g, 
			DigraphVisitorListener<N,E> listener) 
	{
		this.dg = g;
		this.listener = listener;
		this.visitedNodes = new HashSet<N>();
		this.execd = false;
	}
	
	/**
	 * 
	 * @param startingNode
	 */
	public void startVisit(N startingNode) {
		visitNode(startingNode);
		execd = true;
	}
	
	/**
	 * 
	 * @return
	 */
	public boolean hasExecuted() {
		return execd;
	}
	
	/**
	 * 
	 * @param n
	 */
	private void visitNode(N n) {
		visitedNodes.add(n);
		
		listener.processNode(n);
		
		for (E e : dg.getOutgoingEdgesFrom(n)) {
			listener.processEdge(e);
			
			if (!visitedNodes.contains(e.tgt) && listener.shouldFollow(e))
				visitNode(e.tgt);
		}
	}
}
