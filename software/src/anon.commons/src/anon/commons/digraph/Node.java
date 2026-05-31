package anon.commons.digraph;

import java.util.Objects;

/*
 * 
 */
public abstract class Node {
	
	/**
	 * 
	 */
	public int id;
	
	/**
	 * 
	 */
	protected Digraph<?,?> dig;
	
	/**
	 * 
	 */
	@SuppressWarnings("unused")
	private Node() {}
	
	/**
	 * 
	 * @param d
	 * @param id
	 */
	public Node(Digraph<?,?> d, int id) {
		this.dig = d;
		this.id = id;
	}
	
	/**
	 * 
	 * @return
	 */
	protected Digraph<?,?> getGraphInstance() {
		return dig;
	}

	/**
	 * 
	 * @return
	 */	
	@Override
	public int hashCode() {
		return Objects.hash(dig, id);
	}

	/**
	 * 
	 * @return
	 */
	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Node other = (Node) obj;
		return Objects.equals(dig, other.dig) && id == other.id;
	}
	
}
