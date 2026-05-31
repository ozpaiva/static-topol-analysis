package anon.commons.digraph;

/**
 * 
 * @param <N>
 */
public interface NodeSelectionFilter<N extends Node> {
	
	/**
	 * 
	 * @param n
	 * @return
	 */
	boolean shouldInclude(N n);
	
}
