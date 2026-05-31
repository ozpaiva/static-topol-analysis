package anon.commons.digraph;

/**
 * 
 * @param <N>
 * @param <E>
 */
public interface DigraphFilterListener<N extends Node, E extends Edge<N>> {
	
	/**
	 * 
	 * @param g
	 * @param n
	 * @return
	 */
	N getTransposedClone(Digraph<N,E> g, N n);
	
	/**
	 * 
	 * @param e
	 * @param src
	 * @param tgt
	 * @return
	 */
	E getTransposedClone(E e, N src, N tgt);
	
	/**
	 * 
	 * @param n
	 * @return
	 */
	boolean shouldFilter(N n);
	
	/**
	 * 
	 * @param e
	 * @return
	 */
	boolean shouldFilter(E e);
	
	/**
	 * 
	 * @param e
	 * @return
	 */
	boolean shouldFollow(E e);

}
