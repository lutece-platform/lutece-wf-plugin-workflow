/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.modules.archive;

import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;

/**
 * 
 * Interface called by the archival Task. All implementations of the type of archival defined in the task will be called.
 */
public interface IResourceArchiver
{
    /**
     * Tells if this archiver is able to archive the resource. It is called for every archiver before anything is changed: when one of them answers
     * false, the resource keeps its state and its data, and the archive daemon tries it again at its next run. An archiver that answers false writes
     * the reason in the log itself. A resource that this archiver does not handle, or that has nothing to archive, is not a reason to answer false.
     *
     * @param archivalType
     *            the type of archival
     * @param resourceWorkflow
     *            the resource
     * @return false if the resource must not be archived now
     */
    default boolean canArchive( ArchivalType archivalType, ResourceWorkflow resourceWorkflow )
    {
        return true;
    }

    /**
     * Archives the resource.
     * 
     * @param resourceWorkflow
     * @param archivalType
     */
    void archiveResource( ArchivalType archivalType, ResourceWorkflow resourceWorkflow );

    /**
     * Get the name of the implementation
     * 
     * @return
     */
    String getBeanName( );
}
