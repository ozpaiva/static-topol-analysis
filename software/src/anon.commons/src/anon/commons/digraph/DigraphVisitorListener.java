package anon.commons.digraph;

/**
 * 
 * @param <N>
 * @param <E>
 */
public interface DigraphVisitorListener<N extends Node, E extends Edge<N>> {
	
	/**
	 * 
	 * @param n
	 */
	void processNode(N n);
	
	/**
	 * 
	 * @param e
	 */
	void processEdge(E e);
	
	/**
	 * 
	 * @param e
	 * @return
	 */
	boolean shouldFollow(E e);
	
}
