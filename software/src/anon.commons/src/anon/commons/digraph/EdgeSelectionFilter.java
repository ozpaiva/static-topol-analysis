package anon.commons.digraph;

/**
 * 
 * @param <N>
 * @param <E>
 */
public interface EdgeSelectionFilter<N extends Node, E extends Edge<N>> {
	
	/**
	 * 
	 * @param e
	 * @return
	 */
	boolean shouldInclude(E e);	
	
}
